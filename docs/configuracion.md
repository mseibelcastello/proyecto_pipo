# Configuración

Las variables van en un archivo `.env` en la raíz del proyecto. No se sube a git: el modelo es `.env.example`, que se copia y se completa. `dev.sh` lo carga solo. En producción se usa `.env.prod` (ver [produccion.md](produccion.md)).

## Perfiles de Spring

| Perfil | Cuándo se usa | Qué cambia |
|--------|---------------|------------|
| `dev` | Por defecto | Carga 4 productos de ejemplo si no hay ninguno, loguea el SQL, manda los mails al log si no hay SMTP y genera una contraseña de admin si no se define |
| `prod` | `SPRING_PROFILES_ACTIVE=prod` | Sin datos de ejemplo, cookie `Secure` (solo HTTPS), logs en `logs/pipo.log` con rotación, y no arranca sin `PIPO_JWT_SECRET` |
| `test` | Los tests | Base propia (`target/test.db`) y seguridad abierta, salvo en los tests de integración que usan el perfil `seguridad` |

## Variables del backend

| Variable | Por defecto | Para qué |
|----------|-------------|----------|
| `PIPO_JWT_SECRET` | | Clave con la que se firman las sesiones. Mínimo 32 caracteres (`openssl rand -hex 32`). Obligatoria fuera de `dev`; en `dev` se genera una al azar y las sesiones se pierden al reiniciar |
| `PIPO_ADMIN_USER` | `admin` | Nombre del primer administrador |
| `PIPO_ADMIN_PASSWORD` | | Su contraseña, de 8 a 72 caracteres. Se usa solo si no hay usuarios todavía. En `dev`, si falta, se genera una y se muestra una vez en el log («Usuario inicial creado») |
| `PIPO_ADMIN_EMAIL` | | Mail del primer administrador, para que pueda recuperar la cuenta |
| `PIPO_APP_URL` | `http://localhost:3000` | Dirección del front que llevan los links de los mails. Una sola vez `http://` o `https://` al principio y sin barra al final |
| `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD` | | Servidor SMTP. Ejemplo con Gmail abajo |
| `PIPO_MAIL_FROM` | el usuario SMTP | Remitente que ven los destinatarios |
| `PIPO_MAIL_ESPERA` | `30s` | Espera mínima entre dos mails al mismo destinatario |
| `PIPO_CORS_ORIGINS` | `http://localhost:3000` | Orígenes que pueden llamar a la API directo, separados por coma. Con el front de por medio no se usa |
| `PIPO_LOGIN_MAX_FALLOS_USUARIO` | `5` | Fallos de login tolerados contra una cuenta |
| `PIPO_LOGIN_VENTANA` | `15m` | Ventana en la que se cuentan esos fallos, y lo que dura el bloqueo |
| `PIPO_LOGIN_LIMITE_POR_IP` | `false` | Activa el límite por IP (ver [arquitectura](arquitectura.md#intentos-de-login)) |
| `PIPO_LOGIN_MAX_FALLOS_IP` | `20` | Fallos tolerados por IP, si está activo |
| `PIPO_PROXIES_CONFIABLES` | solo `localhost` | Expresión regular de las direcciones de las que se acepta `X-Forwarded-For`. `docker-compose.yml` suma la red interna de Docker |

**Gmail.** El host es `smtp.gmail.com`, el puerto `587` y la cuenta tiene que tener verificación en dos pasos para poder crear una *contraseña de aplicación* de 16 letras. Esa es la que va en `SPRING_MAIL_PASSWORD`, no la contraseña de la cuenta. Si tiene espacios, va entre comillas simples en el `.env`.

## Variables del front y de Docker

| Variable | Por defecto | Para qué |
|----------|-------------|----------|
| `API_URL` | `http://localhost:8080` | Dónde está el backend, visto desde el servidor de Next. En Docker es un argumento de build porque Next fija el destino de `/api` al compilar |
| `PIPO_DEV_ORIGINS` | | Hostnames extra que pueden abrir el servidor de desarrollo, separados por coma (por ejemplo el de Tailscale) |
| `PIPO_TAG` | `latest` | Versión de las imágenes: `latest`, `sha-<commit>` o un número (`1.2.0`). Si se define, `prod.sh` la usa siempre; si no, usa la última que desplegó |
| `PIPO_FRONT_PORT` | `3100` | Puerto del front en la máquina, solo en `127.0.0.1` |

## Propiedades de `application.properties`

Estas no se cambian con variables de entorno, salvo que se agregue la referencia.

| Propiedad | Valor | Para qué |
|-----------|-------|----------|
| `spring.datasource.url` | `jdbc:sqlite:data/database.db` | El archivo de la base, relativo a donde se ejecuta la app |
| `spring.jpa.hibernate.ddl-auto` | `none` | Hibernate no toca el esquema, lo manejan las migraciones |
| `spring.flyway.baseline-on-migrate` | `true` | Una base anterior a Flyway se marca como V1 sin ejecutarla |
| `pipo.jwt.expiration` | `8h` | Duración de la sesión |
| `pipo.jwt.cookie-name` | `pipo_token` | Nombre de la cookie |
| `pipo.jwt.cookie-secure` | `false` (`true` en `prod`) | Si la cookie solo viaja por HTTPS |
| `pipo.mail.cola-maxima` | `100` | Mails que pueden esperar para salir. Si se llena, el registro responde `503` |
| `server.forward-headers-strategy` | `native` | Cómo se lee la IP real detrás de un proxy |
| `server.error.*` | nunca | No se muestran stacktraces ni mensajes internos al cliente |

## Abrir la app desde otro equipo

En desarrollo, abrir `http://<ip-del-servidor>:3000`. El navegador llama a `/api/...` en el propio Next, así que no depende de `localhost` ni de CORS.

Next bloquea en desarrollo los hostnames que no conoce. Los permitidos son `192.168.1.99` y los que se listen en `PIPO_DEV_ORIGINS` (`allowedDevOrigins` en `frontend/next.config.ts`).

Para que los links de los mails abran desde otros equipos, `PIPO_APP_URL` tiene que ser la dirección que usan ellos.
