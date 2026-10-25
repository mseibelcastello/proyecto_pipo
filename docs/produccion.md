# Producción

Producción corre en Docker, con imágenes que arma GitHub Actions, y se publica a internet con Tailscale Funnel. Todo se maneja con `prod.sh`, que es el equivalente de `dev.sh`.

## Cómo se llega a producción

1. Se trabaja en una rama (hoy `santiago`) y se abre un pull request a `main`.
2. El CI corre los tests del backend y del front en cada push y en cada PR.
3. Al mergear en `main`, con todo en verde, el CI arma las imágenes `proyecto_pipo-backend` y `proyecto_pipo-frontend`, con las etiquetas `latest` y `sha-<commit>`, y las sube a `ghcr.io`.
4. En la PC de producción se corre `sudo ./prod.sh update`.
5. Cuando una versión queda bien, se le pone un número (ver [Versiones](#versiones)): `git tag v1.2.0`.

## `prod.sh`

Se corre con `sudo` desde el checkout de producción, el que tiene el `.env.prod`.

```bash
sudo ./prod.sh start                 # prende la app (puerto 3100, solo local) y publica la URL
sudo ./prod.sh stop                  # corta la URL y apaga la app; la base se conserva
sudo ./prod.sh restart
sudo ./prod.sh status                # contenedores, Funnel, respuesta de la URL y último respaldo
sudo ./prod.sh update                # respaldo + imágenes nuevas + reinicio; si no arrancan, vuelve a la versión anterior
sudo ./prod.sh update 1.2.0          # una versión puntual: un número o sha-<commit> (también sirve para volver atrás)
sudo ./prod.sh backup                # respaldo de la base ahora (guarda los últimos 10 en ~/respaldos-pipo)
sudo ./prod.sh restore               # lista los respaldos
sudo ./prod.sh restore <respaldo> [versión]   # vuelve la base a un respaldo y, si se indica, la app a esa versión
```

`prod.sh` recuerda la última versión que se desplegó (en `~/.pipo-version`): un `restart` no vuelve a `latest`. `status` muestra la versión y el commit que está corriendo.

## Versiones

Las imágenes tienen estas etiquetas en `ghcr.io`:

| Etiqueta | De dónde sale | Para qué sirve |
|----------|---------------|----------------|
| `latest` | Cada merge a `main` | Lo último. Es lo que baja `update` sin argumento |
| `sha-<commit>` | Cada merge a `main` | Una versión exacta, ligada a su commit. Para volver atrás |
| `1.2.0` | Una etiqueta de git `v1.2.0` | Una versión con nombre, que la limpieza nunca borra |

**Cómo sacar una versión con número.** Con `main` al día y el CI en verde en el commit que se quiere publicar:

```bash
git checkout main && git pull
git tag v1.2.0
git push origin v1.2.0
```

El workflow `release.yml` no vuelve a compilar: le pone el número `1.2.0` a las imágenes que ya pasaron los tests para ese commit, y crea el *release* en GitHub con las notas generadas. Si el CI de `main` todavía está armando las imágenes, espera hasta 15 minutos. La etiqueta tiene que apuntar a un commit que esté en `main`. Si falla, se puede volver a correr para la misma etiqueta sin crear otra: *Actions → Release → Run workflow* (rama `main`) e indicando la etiqueta, por ejemplo `v0.1.1`. El workflow le agrega la etiqueta al mismo manifiesto de la imagen (como `crane tag`) y falla si el resultado no es idéntico: no sirve `docker pull/tag/push`, porque según el Docker del equipo reescribe la imagen.

Después, en la PC: `sudo ./prod.sh update 1.2.0`.

## Volver atrás

Se vuelve a una versión que ya está en `ghcr.io`, sin recompilar. Primero se ve cuál era: al terminar, `update` imprime el comando exacto para volver, con el `sha-<commit>` de la versión anterior.

**Caso 1: la versión nueva no cambió la base de datos.**

```bash
sudo ./prod.sh update sha-137cc02     # o un número: update 1.1.0
```

**Caso 2: la versión nueva trajo una migración** (hay un archivo nuevo en `src/main/resources/db/migration/`). Al arrancar, el backend modificó la base, y la versión vieja no entiende la base nueva. Hay que volver las dos cosas juntas, con el respaldo que hizo `update` antes de empezar:

```bash
sudo ./prod.sh restore                              # ver los respaldos y elegir el anterior a la actualización
sudo ./prod.sh restore database-20261025-041612.db sha-137cc02
```

`restore` pide confirmación (hay que escribir `SI`), hace antes un respaldo de seguridad del estado actual, baja la versión indicada **antes** de apagar nada (si no existe, no toca la app) y recién entonces reemplaza la base y reinicia. Los datos que se cargaron después del respaldo se pierden: para eso está el respaldo de seguridad.

Si el backend nuevo ni siquiera arranca, `update` vuelve solo a la versión anterior.

## Limpieza de imágenes

Las imágenes no se borran solas: cada merge suma una versión `sha-<commit>` en `ghcr.io`, y el almacenamiento de Packages es limitado (500 MB en el plan Free).

- **En `ghcr.io`.** El workflow `limpieza.yml` corre los lunes y deja las 10 versiones `sha-<commit>` más nuevas de cada imagen, más `latest` y todas las que tienen número. Las versiones sin etiqueta no se tocan, porque algunas son partes de una imagen. Para ver qué borraría sin borrar nada: *Actions → Limpieza → Run workflow*, sin tildar "aplicar". Si da 403, crear un token personal con `delete:packages` y guardarlo como secreto `PAQUETES_TOKEN`. Las reglas están en `.github/scripts/limpiar-imagenes.sh`.
- **En la PC.** `update` borra al terminar las imágenes viejas que quedaron sin etiqueta (`docker image prune`, nunca `-a`, que borraría las que sirven para volver atrás).
- **Los respaldos** de la base: `prod.sh` guarda los últimos 10 en `~/respaldos-pipo`.

Para volver atrás hay que elegir una versión que siga existiendo: con 10 versiones conservadas, son las últimas 10 merges.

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

El CI (`.github/workflows/ci.yml`) corre el backend con `./mvnw verify` y el front con `npm ci`, lint, tests y build. Si se sube otro commit a un PR, cancela la corrida anterior. Hay otros dos workflows: `release.yml` (le pone número a las imágenes cuando se sube una etiqueta `v1.2.0`) y `limpieza.yml` (borra las imágenes viejas), explicados más arriba.
