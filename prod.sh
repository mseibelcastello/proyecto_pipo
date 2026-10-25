#!/usr/bin/env bash
# Producción de pipo: la app en Docker (imágenes del CI en ghcr.io) y su URL pública con Tailscale Funnel.
# Es el equivalente de dev.sh para producción. Se corre desde el checkout de producción (el que tiene .env.prod).
#
#   sudo ./prod.sh start            prende la app y publica la URL
#   sudo ./prod.sh stop             corta la URL y apaga la app (la base se conserva)
#   sudo ./prod.sh restart          stop + start
#   sudo ./prod.sh status           estado de todo, sin cambiar nada
#   sudo ./prod.sh update [tag]     respaldo, baja las imágenes nuevas y reinicia; si no arrancan, vuelve atrás
#   sudo ./prod.sh backup           respaldo de la base ahora
#
# El tag es latest o sha-<commit> (para volver a una versión); también se puede fijar con PIPO_TAG en .env.prod.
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

URL="$(leer_env PIPO_APP_URL)"
PUERTO="$(leer_env PIPO_FRONT_PORT)"; PUERTO="${PUERTO:-3100}"
TAG="${2:-$(leer_env PIPO_TAG)}"; TAG="${TAG:-latest}"
export PIPO_FRONT_PORT="$PUERTO" PIPO_TAG="$TAG"

USUARIO="${SUDO_USER:-root}"
CASA="$(getent passwd "$USUARIO" | cut -d: -f6)"
RESPALDOS="$CASA/respaldos-pipo"
IMG_B="ghcr.io/mseibelcastello/proyecto_pipo-backend:$TAG"
IMG_F="ghcr.io/mseibelcastello/proyecto_pipo-frontend:$TAG"

backend_sano() { [ "$(docker inspect -f "{{.State.Health.Status}}" "$(docker compose ps -q backend)" 2>/dev/null)" = healthy ]; }
esperar_sano() { local i; for i in $(seq 1 45); do backend_sano && return 0; sleep 4; done; return 1; }
http() { curl -s -m 15 -o /dev/null -w "%{http_code}" "$1" 2>/dev/null || true; }
id_de() { docker image inspect -f "{{.Id}}" "$1" 2>/dev/null || echo "-"; }
git_dueno() { sudo -u "$USUARIO" git "$@"; }          # git con el dueño del repo, no como root

iniciar() {
  echo "Levantando la app..."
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
  [ -z "$(docker compose ps -q --status running 2>/dev/null)" ] && echo "(apagada)"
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
  respaldo

  local ant_b ant_f; ant_b="$(id_de "$IMG_B")"; ant_f="$(id_de "$IMG_F")"
  docker compose pull || { echo "No pude bajar las imágenes (¿venció el login a ghcr.io? ver docker login)."; exit 1; }
  if [ "$ant_b" = "$(id_de "$IMG_B")" ] && [ "$ant_f" = "$(id_de "$IMG_F")" ] && [ -n "$(docker compose ps -q --status running)" ]; then
    echo "Ya está en la última versión ($TAG). No hay nada que reiniciar."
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
  estado
  echo "Listo: versión $TAG."
}

case "${1:-}" in
  start)   iniciar ;;
  stop)    detener ;;
  restart) detener; echo; iniciar ;;
  status)  estado ;;
  update)  actualizar ;;
  backup)  respaldo ;;
  *) echo "Uso: sudo $0 start | stop | restart | status | update [tag] | backup"; exit 1 ;;
esac
