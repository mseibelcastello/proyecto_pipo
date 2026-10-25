#!/usr/bin/env bash
# Borra versiones viejas de una imagen de ghcr.io. Lo usa .github/workflows/limpieza.yml.
#
#   limpiar-imagenes.sh <dueño> <paquete> [--conservar N] [--aplicar]
#
# Sin --aplicar solo muestra qué borraría. Reglas:
#   - Se ordenan por fecha las versiones que tienen una etiqueta sha-<commit> y se conservan las N más nuevas (10).
#   - De las demás se borran las que no están protegidas. Protegidas: "latest" y las que tienen número (1.2.0).
#   - Las versiones sin ninguna etiqueta NO se tocan: algunas son partes de una imagen y borrarlas la rompe.
#
# Para probarlo sin GitHub: VERSIONES_JSON=archivo.json (la respuesta de la API de versiones del paquete).
set -euo pipefail

DUENO="${1:?Falta el dueño de la cuenta (ej: mseibelcastello)}"
PAQUETE="${2:?Falta el nombre del paquete (ej: proyecto_pipo-backend)}"
shift 2
CONSERVAR=10
APLICAR=no
while [ $# -gt 0 ]; do
  case "$1" in
    --conservar) CONSERVAR="${2:?--conservar necesita un número}"; shift 2 ;;
    --aplicar)   APLICAR=si; shift ;;
    *) echo "Argumento desconocido: $1"; exit 1 ;;
  esac
done
# Con menos de 3 no quedaría de dónde volver atrás.
if ! [[ "$CONSERVAR" =~ ^[0-9]+$ ]] || [ "$CONSERVAR" -lt 3 ]; then
  echo "--conservar tiene que ser un número de 3 o más (recibí: $CONSERVAR)"; exit 1
fi

if [ -n "${VERSIONES_JSON:-}" ]; then
  [ "$APLICAR" = si ] && { echo "VERSIONES_JSON es solo para probar: no se puede combinar con --aplicar"; exit 1; }
  versiones=$(jq -s 'add // []' "$VERSIONES_JSON")
else
  versiones=$(gh api --paginate "/users/$DUENO/packages/container/$PAQUETE/versions?per_page=100" | jq -s 'add // []')
fi

plan=$(jq -r --argjson n "$CONSERVAR" '
  def etiquetas: (.metadata.container.tags // []);
  def protegida: any(etiquetas[]; . == "latest" or test("^[0-9]+\\.[0-9]+\\.[0-9]+$"));
  def con_sha: any(etiquetas[]; startswith("sha-"));
  [ .[] | select(con_sha) ] | sort_by(.created_at) | reverse
  | to_entries[]
  | .key as $i | .value
  | [ (if ($i + 1) <= $n or protegida then "conservar" else "borrar" end),
      (.id | tostring), (etiquetas | join(",")), .created_at ]
  | @tsv' <<< "$versiones")

sin_etiqueta=$(jq '[ .[] | select((.metadata.container.tags // []) | length == 0) ] | length' <<< "$versiones")
total=$(jq 'length' <<< "$versiones")

echo "Paquete $PAQUETE: $total versiones ($sin_etiqueta sin etiqueta, que no se tocan). Se conservan las $CONSERVAR más nuevas con sha-<commit>, latest y las numeradas."
printf '%-10s %-12s %-22s %s\n' ACCIÓN ID FECHA ETIQUETAS
borrar=0
while IFS=$'\t' read -r accion id etiquetas fecha; do
  [ -n "${accion:-}" ] || continue
  printf '%-10s %-12s %-22s %s\n' "$accion" "$id" "$fecha" "$etiquetas"
  if [ "$accion" = borrar ]; then
    borrar=$((borrar + 1))
    if [ "$APLICAR" = si ]; then
      gh api -X DELETE "/users/$DUENO/packages/container/$PAQUETE/versions/$id" --silent
    fi
  fi
done <<< "$plan"

if [ "$APLICAR" = si ]; then
  echo "Borradas: $borrar"
else
  echo "Se borrarían: $borrar (no se borró nada: falta --aplicar)"
fi
