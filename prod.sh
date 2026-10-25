#!/usr/bin/env bash
# Producción de pipo: la app en Docker (imágenes del CI en ghcr.io) y su URL pública con Tailscale Funnel.
# Es el equivalente de dev.sh para producción. Se corre desde el checkout de producción (el que tiene .env.prod).
#
#   sudo ./prod.sh start                       prende la app y publica la URL
#   sudo ./prod.sh stop                        corta la URL y apaga la app (la base se conserva)
#   sudo ./prod.sh restart                     stop + start
#   sudo ./prod.sh status                      estado de todo, sin cambiar nada
#   sudo ./prod.sh update [versión]            respaldo, baja las imágenes y reinicia; si no arrancan, vuelve atrás
#   sudo ./prod.sh backup                      respaldo de la base ahora
#   sudo ./prod.sh restore                     lista los respaldos
#   sudo ./prod.sh restore <respaldo> [versión]   vuelve la base a un respaldo (y, si se indica, la app a esa versión)
#
# La versión es latest (lo último de main), sha-<commit> (un commit puntual, ej: sha-137cc02) o un número (1.2.0,
# la que se crea con git tag v1.2.0). Se recuerda la última que se desplegó: un restart no vuelve a latest.
# También se puede fijar con PIPO_TAG en .env.prod.
# Nunca uses "docker compose down -v": borra la base de datos de producción.
# Hace falta sudo porque el login a ghcr.io (docker login) está guardado para root.
set -uo pipefail

[ "$(id -u)" -eq 0 ] || { echo "Correlo con sudo:  sudo $0 ${1:-}"; exit 1; }

DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$DIR" || exit 1
# Sin .env.prod esto no es producción: compose crearía un volumen nuevo y vacío en otra carpeta.
[ -f .env.prod ] || { echo "No hay .env.prod en $DIR: este no es el checkout de producción (ver .env.example)."; exit 1; }

# Valor de una variable de .env.prod, sin cargar el archivo (las claves pueden tener espacios o símbolos).
leer_env() { grep -E "^$1=" .env.prod | tail -1 | cut -d= -f2- | sed -e "s/^[\"\x27]//" -e "s/[\"\x27]\$//" || true; }

USUARIO="${SUDO_USER:-root}"
CASA="$(getent passwd "$USUARIO" | cut -d: -f6)"
RESPALDOS="$CASA/respaldos-pipo"
ESTADO="$CASA/.pipo-version"        # última versión desplegada (la guardan update y restore)

URL="$(leer_env PIPO_APP_URL)"
PUERTO="$(leer_env PIPO_FRONT_PORT)"; PUERTO="${PUERTO:-3100}"

VERSION_VALIDA='^(latest|sha-[0-9a-f]{7,40}|[0-9]+\.[0-9]+\.[0-9]+)$'
validar_version() {
  [[ "$1" =~ $VERSION_VALIDA ]] || { echo "Versión inválida: \"$1\". Usá latest, sha-<commit> (ej: sha-137cc02) o un número (ej: 1.2.0)."; exit 1; }
}
PIN="$(leer_env PIPO_TAG)"
GUARDADA="$(cat "$ESTADO" 2>/dev/null || true)"
[[ "$GUARDADA" =~ $VERSION_VALIDA ]] || GUARDADA=""
if [ "${1:-}" = update ]; then
  TAG="${2:-${PIN:-latest}}"        # update sin versión es "lo último", salvo que .env.prod fije una
else
  TAG="${PIN:-${GUARDADA:-latest}}" # el resto sigue con la versión que está desplegada
fi
validar_version "$TAG"
export PIPO_FRONT_PORT="$PUERTO" PIPO_TAG="$TAG"
IMG_B="ghcr.io/mseibelcastello/proyecto_pipo-backend:$TAG"
IMG_F="ghcr.io/mseibelcastello/proyecto_pipo-frontend:$TAG"

backend_sano() { [ "$(docker inspect -f "{{.State.Health.Status}}" "$(docker compose ps -q backend)" 2>/dev/null)" = healthy ]; }
esperar_sano() { local i; for i in $(seq 1 45); do backend_sano && return 0; sleep 4; done; return 1; }
http() { curl -s -m 15 -o /dev/null -w "%{http_code}" "$1" 2>/dev/null || true; }
id_de() { docker image inspect -f "{{.Id}}" "$1" 2>/dev/null || echo "-"; }
git_dueno() { sudo -u "$USUARIO" git "$@"; }          # git con el dueño del repo, no como root
guardar_version() { echo "$TAG" > "$ESTADO"; chown "$USUARIO": "$ESTADO" 2>/dev/null || true; }

# Imagen (con su etiqueta) con la que se creó el contenedor en ejecución de un servicio; vacío si no está corriendo.
imagen_pedida_de() {
  local cid; cid="$(docker compose ps -q --status running "$1" 2>/dev/null | head -1)"
  [ -n "$cid" ] || return 0
  docker inspect -f '{{.Config.Image}}' "$cid" 2>/dev/null || true
}

# Commit del que salió la imagen del backend que está corriendo (lo deja el CI como etiqueta de la imagen).
commit_corriendo() {
  local cid; cid="$(docker compose ps -q --status running backend 2>/dev/null | head -1)"
  [ -n "$cid" ] || return 0
  docker inspect -f '{{index .Config.Labels "org.opencontainers.image.revision"}}' "$cid" 2>/dev/null || true
}

iniciar() {
  echo "Levantando la app (versión $TAG)..."
  docker compose up -d --no-build || exit 1
  esperar_sano || { echo "ERROR: el backend no quedó sano. Logs:"; docker compose logs --tail 20 backend; exit 1; }
  echo "Publicando la URL (puerto $PUERTO)..."
  tailscale funnel --bg "$PUERTO" >/dev/null 2>&1 || { echo "ERROR: no pude activar el Funnel."; exit 1; }
  sleep 4
  estado
}

detener() {
  echo "Cortando la URL pública..."
  tailscale funnel --https=443 off >/dev/null 2>&1 || true
  echo "Apagando la app (los datos se conservan)..."
  docker compose stop
  echo
  estado
}

estado() {
  echo "== App (versión $TAG)"
  docker compose ps --format "table {{.Service}}\t{{.Status}}" 2>/dev/null
  if [ -z "$(docker compose ps -q --status running 2>/dev/null)" ]; then
    echo "(apagada)"
  else
    local rev; rev="$(commit_corriendo)"
    if [ -n "$rev" ]; then echo "Commit corriendo: ${rev:0:7}"; else echo "Commit corriendo: desconocido (la imagen no trae esa etiqueta)"; fi
  fi
  echo "== URL pública"
  local F; F="$(tailscale funnel status 2>/dev/null || true)"
  if [[ "$F" == *"Funnel on"* ]]; then
    local destino; destino="$(grep -o "127.0.0.1:[0-9]*" <<< "$F" | head -1 | cut -d: -f2)"
    echo "Funnel: ENCENDIDO  ${URL:-?}  -> localhost:${destino:-?}"
    [ -n "$URL" ] && echo "Respuesta de $URL/login: HTTP $(http "$URL/login")"
  else
    echo "Funnel: APAGADO (nadie entra desde afuera)"
  fi
  echo "== Local"
  echo "Puerto $PUERTO en esta PC: HTTP $(http "http://127.0.0.1:$PUERTO/login")"
  local r; r="$(ls -1t "$RESPALDOS"/database-*.db 2>/dev/null | head -1)"
  [ -n "$r" ] && echo "Último respaldo: $(basename "$r")" || echo "Último respaldo: ninguno"
}

# Copia consistente de la base (API de backup de SQLite, sirve con la app andando). Guarda los últimos 10.
respaldo() {
  local vol origen dest
  vol="$(docker volume ls -q --filter name=pipo-data | head -1)"
  [ -n "$vol" ] || { echo "Aviso: no hay volumen de base para respaldar todavía."; return 0; }
  sudo -u "$USUARIO" mkdir -p "$RESPALDOS"
  origen="$(docker volume inspect -f "{{.Mountpoint}}" "$vol")/database.db"
  dest="$RESPALDOS/database-$(date +%Y%m%d-%H%M%S).db"
  if python3 -c "import sqlite3,sys; s=sqlite3.connect(\"file:\"+sys.argv[1]+\"?mode=ro\",uri=True); d=sqlite3.connect(sys.argv[2]); s.backup(d)" "$origen" "$dest" 2>/dev/null; then
    chown "$USUARIO": "$dest"; chmod 600 "$dest"
    echo "Respaldo: $dest"
    ls -1t "$RESPALDOS"/database-*.db | tail -n +11 | xargs -r rm -f
  else
    echo "Aviso: todavía no hay base para respaldar (primer arranque)."
  fi
}

actualizar() {
  # Archivos del compose al día, solo si este checkout está en main.
  local rama; rama="$(git_dueno rev-parse --abbrev-ref HEAD)"
  if [ "$rama" = "main" ]; then
    git_dueno fetch -q && git_dueno merge -q --ff-only origin/main || echo "Aviso: no pude actualizar docker-compose.yml desde main."
  else
    echo "Aviso: este checkout está en la rama \"$rama\", no en main."
  fi

  # Lo que corre hoy, para poder decir cómo volver.
  # Primero de lo que está corriendo; si la app estaba apagada, de la imagen que ya estaba descargada.
  local rev_ant volver=""
  rev_ant="$(commit_corriendo)"
  [ -n "$rev_ant" ] || rev_ant="$(docker image inspect -f '{{index .Config.Labels "org.opencontainers.image.revision"}}' "$IMG_B" 2>/dev/null || true)"
  [ -n "$rev_ant" ] && volver="sha-${rev_ant:0:7}"
  [ -z "$volver" ] && [ -n "$GUARDADA" ] && [ "$GUARDADA" != latest ] && volver="$GUARDADA"

  respaldo

  local ant_b ant_f; ant_b="$(id_de "$IMG_B")"; ant_f="$(id_de "$IMG_F")"
  docker compose pull || { echo "No pude bajar las imágenes de la versión $TAG (¿existe? ¿venció el login a ghcr.io? ver docker login)."; exit 1; }
  # "Ya está" solo si lo que corre salió de esa misma etiqueta (si no, después de volver atrás a un sha-<commit>
  # un update a latest diría que no hay nada que hacer) y la imagen no cambió al bajarla.
  if [ "$ant_b" = "$(id_de "$IMG_B")" ] && [ "$ant_f" = "$(id_de "$IMG_F")" ] \
     && [ "$(imagen_pedida_de backend)" = "$IMG_B" ] && [ "$(imagen_pedida_de frontend)" = "$IMG_F" ]; then
    echo "Ya está corriendo la versión $TAG. No hay nada que reiniciar."
    guardar_version
    docker compose ps --format "table {{.Service}}\t{{.Status}}"
    return 0
  fi

  docker compose up -d --no-build
  if ! esperar_sano; then
    echo "ERROR: el backend nuevo no quedó sano. Logs:"; docker compose logs --tail 25 backend
    if [ "$ant_b" != "-" ]; then
      echo "Vuelvo a la versión anterior..."
      docker tag "$ant_b" "$IMG_B"; [ "$ant_f" != "-" ] && docker tag "$ant_f" "$IMG_F"
      docker compose up -d --no-build
    fi
    exit 1
  fi
  sleep 5
  guardar_version
  docker image prune -f >/dev/null 2>&1 || true     # saca las imágenes viejas que quedaron sin etiqueta
  estado
  echo "Listo: versión $TAG."
  echo
  local nuevo; nuevo="$(commit_corriendo)"
  if [ -n "$volver" ] && [ "$volver" != "sha-${nuevo:0:7}" ]; then
    echo "Para volver a la versión anterior:                 sudo $0 update $volver"
    echo "Si esta versión cambió la base (migración), además: sudo $0 restore <respaldo> $volver"
    echo "   (los respaldos se ven con: sudo $0 restore)"
  else
    echo "No sé cuál era la versión anterior (la imagen que había no traía el commit). Para volver a una:"
    echo "   sudo $0 update sha-<commit>       (los commits están en GitHub); con migración: sudo $0 restore <respaldo> sha-<commit>"
  fi
}

# Vuelve la base a un respaldo y, si se indica una versión, también la app. Es lo que hace falta para volver atrás
# cuando la versión nueva migró la base: la app vieja no entiende una base migrada.
restaurar() {
  local archivo="${1:-}" nueva="${2:-}"
  if [ -z "$archivo" ]; then
    echo "Respaldos en $RESPALDOS (del más nuevo al más viejo):"
    ls -1t "$RESPALDOS"/database-*.db 2>/dev/null | head -10 | while read -r f; do
      echo "  $(basename "$f")   $(du -h "$f" | cut -f1)   $(date -r "$f" '+%d/%m %H:%M')"
    done
    echo "Para restaurar:  sudo $0 restore <respaldo> [versión]    (ej: sudo $0 restore database-20261025-041612.db sha-137cc02)"
    return 0
  fi
  [ -f "$archivo" ] || archivo="$RESPALDOS/$archivo"
  [ -f "$archivo" ] || { echo "No encuentro el respaldo: $1"; exit 1; }
  [ -n "$nueva" ] && { validar_version "$nueva"; TAG="$nueva"; export PIPO_TAG="$TAG"; }

  # Una copia aparte: el respaldo de seguridad de más abajo rota los archivos y podría borrar justo este.
  local copia; copia="$(mktemp)"; trap 'rm -f "$copia"' EXIT
  cp "$archivo" "$copia"
  python3 -c "import sqlite3,sys; c=sqlite3.connect('file:'+sys.argv[1]+'?mode=ro',uri=True); sys.exit(0 if c.execute('pragma integrity_check').fetchone()[0]=='ok' else 1)" "$copia" \
    || { echo "El respaldo está dañado o no es una base de SQLite. No se tocó nada."; exit 1; }

  echo "Se va a reemplazar la base de producción por: $(basename "$archivo")"
  echo "Todo lo que se cargó después de esa fecha se pierde (antes se hace un respaldo de seguridad del estado actual)."
  [ -n "$nueva" ] && echo "Y la app va a pasar a la versión: $TAG"
  [ -t 0 ] || { echo "Hace falta una terminal para confirmar."; exit 1; }
  local r; read -r -p "Escribí SI para continuar: " r
  [ "$r" = SI ] || { echo "Cancelado."; exit 1; }

  if [ -n "$nueva" ]; then   # se baja antes de apagar nada: si no existe, no se toca la app
    docker compose pull || { echo "No pude bajar la versión $TAG. No se tocó nada."; exit 1; }
  fi
  echo "Respaldo de seguridad del estado actual..."; respaldo
  docker compose stop

  local vol destino
  vol="$(docker volume ls -q --filter name=pipo-data | head -1)"
  [ -n "$vol" ] || { echo "No encuentro el volumen de la base."; exit 1; }
  destino="$(docker volume inspect -f "{{.Mountpoint}}" "$vol")"
  rm -f "$destino"/database.db-wal "$destino"/database.db-shm "$destino"/database.db-journal
  cp "$copia" "$destino/database.db"
  chown 10001:10001 "$destino/database.db"; chmod 600 "$destino/database.db"   # 10001 = el usuario de la imagen

  docker compose up -d --no-build
  esperar_sano || { echo "ERROR: el backend no quedó sano. Logs:"; docker compose logs --tail 25 backend; exit 1; }
  guardar_version
  estado
  echo "Listo: base restaurada desde $(basename "$archivo"), versión $TAG."
}

case "${1:-}" in
  start)   iniciar ;;
  stop)    detener ;;
  restart) detener; echo; iniciar ;;
  status)  estado ;;
  update)  actualizar ;;
  backup)  respaldo ;;
  restore) restaurar "${2:-}" "${3:-}" ;;
  *) echo "Uso: sudo $0 start | stop | restart | status | update [versión] | backup | restore [respaldo [versión]]"; exit 1 ;;
esac
