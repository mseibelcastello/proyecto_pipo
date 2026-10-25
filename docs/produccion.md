# Producción

Producción corre en Docker, con imágenes que arma GitHub Actions, y se publica a internet con Tailscale Funnel. Todo se maneja con `prod.sh`, que es el equivalente de `dev.sh`.

## Cómo se llega a producción

1. Se trabaja en una rama (hoy `santiago`) y se abre un pull request a `main`.
2. El CI corre los tests del backend y del front en cada push y en cada PR.
3. Al mergear en `main`, con todo en verde, el CI arma las imágenes `proyecto_pipo-backend` y `proyecto_pipo-frontend`, con las etiquetas `latest` y `sha-<commit>`, y las sube a `ghcr.io`.
4. En la PC de producción se corre `sudo ./prod.sh update`.

## `prod.sh`

Se corre con `sudo` desde el checkout de producción, el que tiene el `.env.prod`.

```bash
sudo ./prod.sh start                 # prende la app (puerto 3100, solo local) y publica la URL
sudo ./prod.sh stop                  # corta la URL y apaga la app; la base se conserva
sudo ./prod.sh restart
sudo ./prod.sh status                # contenedores, Funnel, respuesta de la URL y último respaldo
sudo ./prod.sh update                # respaldo + imágenes nuevas + reinicio; si no arrancan, vuelve a la versión anterior
sudo ./prod.sh update sha-<commit>   # una versión puntual (también sirve para volver atrás)
sudo ./prod.sh backup                # respaldo de la base ahora (guarda los últimos 10 en ~/respaldos-pipo)
```

## Cómo está armado

- **Imágenes.** `Dockerfile` (backend) y `frontend/Dockerfile` compilan adentro; la imagen final solo trae el JRE o Node y corre sin root. El front usa la salida `standalone` de Next.
- **`docker-compose.yml`** levanta backend y front. El backend no publica puertos: solo el front lo alcanza, por la red interna de Docker. El front escucha únicamente en `127.0.0.1`; la entrada pública va por Tailscale Funnel o por un proxy con HTTPS.
- **Datos.** La base y los logs viven en volúmenes de Docker (`pipo-data` y `pipo-logs`).
- **Perfil.** Las imágenes ya traen `SPRING_PROFILES_ACTIVE=prod`. El backend exige HTTPS (cookie `Secure`) y no carga datos de ejemplo.

Para compilar en la propia PC en vez de bajar las imágenes: `docker compose up -d --build`.

## `.env.prod`

Tiene los secretos de producción. No se sube a git; el modelo es `.env.example`.

| Variable | Notas |
|----------|-------|
| `PIPO_ADMIN_USER`, `PIPO_ADMIN_PASSWORD` | Para crear el primer administrador. Solo se usan la primera vez |
| `PIPO_JWT_SECRET` | Obligatoria |
| `PIPO_APP_URL` | La URL pública. `prod.sh` también la usa para comprobar el estado |
| `PIPO_CORS_ORIGINS` | Orígenes permitidos |
| `SPRING_MAIL_*` | El SMTP, para los mails de cuenta |
| `PIPO_FRONT_PORT`, `PIPO_TAG` | Opcionales: el puerto (3100) y fijar una versión |

Todas las variables están explicadas en [configuracion.md](configuracion.md).

## Cuidados

- **Nunca correr `docker compose down -v`.** Borra los volúmenes y con ellos la base.
- **Respaldo antes de una migración.** `prod.sh update` ya lo hace solo. Si se actualiza por otro camino, `sudo ./prod.sh backup` primero.
- **Cambiar `PIPO_JWT_SECRET`** deja a todos sin sesión: tienen que volver a entrar.
- **Acceso a `ghcr.io`.** El repositorio es privado, así que la PC necesita `sudo docker login ghcr.io` con un token que tenga permiso `read:packages`. El token vence y hay que renovarlo.
- **Destino de `/api` en el front.** Next lo fija al compilar (`API_URL`), por eso es un argumento de build en `frontend/Dockerfile` y en `docker-compose.yml`.

## Tests y CI

```bash
./mvnw test                  # backend
cd frontend && npm test      # front (Vitest)
cd frontend && npm run lint
```

**Backend.** Hay tests de validaciones (`*RequestTests`), de la lógica de los servicios con repositorios simulados y sin levantar Spring (`*ServiceTests`), de las tablas y los repositorios con `@DataJpaTest`, y de integración con `MockMvc`. Los que prueban seguridad (`AuthControllerTests`, `UsuarioControllerTests`, `LimiteDeLoginControllerTests`) usan el perfil `seguridad`, con los filtros, la cookie y el JWT reales, cada uno con su propia base en `target/`. `CorreoEspia` reemplaza al envío de mails para poder leer los links. `MigracionUsuariosTests` prueba las migraciones con datos viejos. Todos usan una base propia y no tocan `data/database.db`.

**Front.** Hay un `*.test.ts(x)` junto a cada archivo: la lógica de `lib/`, las llamadas de `services/api.ts` con `fetch` simulado, los hooks, los componentes con interacción y `proxy.ts`.

El CI (`.github/workflows/ci.yml`) corre el backend con `./mvnw verify` y el front con `npm ci`, lint, tests y build.
