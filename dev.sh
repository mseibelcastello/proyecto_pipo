#!/usr/bin/env bash
# Levanta el backend (Spring, :8080) y el front (Next.js, :3000) juntos.
# Ctrl+C apaga los dos.
cd "$(dirname "$0")"

# Carga las variables de .env (usuario admin, clave de firma, etc.). No se versiona: copiar .env.example.
# Con ENV_FILE=otro-archivo ./dev.sh se usa otro archivo.
ENV_FILE="${ENV_FILE:-.env}"
if [ -f "$ENV_FILE" ]; then
	set -a
	. "$ENV_FILE"
	set +a
else
	echo "Aviso: no hay $ENV_FILE (se genera una contraseña de admin al azar, mirá el log del backend). Ver .env.example"
fi

# Usa Node de nvm si está disponible (el Node del sistema puede ser viejo).
export NVM_DIR="${NVM_DIR:-$HOME/.nvm}"
[ -s "$NVM_DIR/nvm.sh" ] && . "$NVM_DIR/nvm.sh" && nvm use --lts >/dev/null

[ -d frontend/node_modules ] || (cd frontend && npm install)

# Mata un proceso y todos sus descendientes.
kill_tree() {
	local hijo
	for hijo in $(pgrep -P "$1" 2>/dev/null); do
		kill_tree "$hijo"
	done
	kill -TERM "$1" 2>/dev/null
}

pids=()
cleanup() {
	trap - INT TERM EXIT
	echo; echo "Apagando..."
	for pid in "${pids[@]}"; do
		kill_tree "$pid"
	done
	wait 2>/dev/null
}
trap cleanup INT TERM EXIT

echo "Backend  -> http://localhost:8080"
./mvnw -q spring-boot:run > >(sed -u 's/^/[back]  /') 2>&1 &
pids+=($!)

# El backend tarda unos segundos en compilar y arrancar. Si el front arranca antes, las pantallas que
# abre el navegador fallan con ECONNREFUSED. Cualquier respuesta (incluso 401) significa que ya escucha.
echo "Esperando al backend..."
for _ in $(seq 1 90); do
	curl -s -o /dev/null http://localhost:8080/api/ping && break
	sleep 1
done

echo "Frontend -> http://localhost:3000"
(cd frontend && exec npm run dev) > >(sed -u 's/^/[front] /') 2>&1 &
pids+=($!)

wait
