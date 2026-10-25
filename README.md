# Pipo

Aplicación web para una fábrica de pizzas y empanadas. Hoy sirve para:

- cargar y editar los **productos** con su precio,
- cargar el **stock del día** y ver cuánto queda de cada uno,
- **crear cuentas**: cualquiera la pide desde el login, confirma su mail y un administrador la acepta,
- **recuperar** el usuario o la contraseña por mail.

Falta la parte de pedidos (las ventas que van descontando el stock). El backend ya sabe descontar, pero todavía no hay pantalla ni endpoint para eso.

Son dos programas: un backend en Spring Boot con una API REST sobre SQLite, y un front en Next.js que la consume.

## Documentación

| Tema | Archivo |
|------|---------|
| Endpoints, pedidos, respuestas y errores | [docs/api.md](docs/api.md) |
| Diagrama entidad-relación, tablas y migraciones | [docs/base-de-datos.md](docs/base-de-datos.md) |
| Cómo está armado el backend y el front, cuentas y seguridad | [docs/arquitectura.md](docs/arquitectura.md) |
| Variables de entorno y perfiles | [docs/configuracion.md](docs/configuracion.md) |
| Docker, CI, `prod.sh` y tests | [docs/produccion.md](docs/produccion.md) |
| Detalles del front (scripts, estructura) | [frontend/README.md](frontend/README.md) |

## Tecnologías

- **Backend:** Java 25, Spring Boot 4.1, Spring Security con JWT en cookie, Spring Data JPA, Flyway, Spring Mail.
- **Base de datos:** SQLite.
- **Front:** Next.js 16, React 19 y TypeScript, con CSS propio y sin librerías de UI.
- **Tests:** JUnit 5, Mockito y MockMvc en el backend; Vitest y Testing Library en el front.
- **Despliegue:** Docker Compose y GitHub Actions.

## Cómo correrlo

Hace falta JDK 25 y Node 20.9 o más (se desarrolla con la 24 LTS). Maven no hace falta: el wrapper (`mvnw`) lo descarga solo la primera vez.

```bash
cp .env.example .env     # completar PIPO_ADMIN_PASSWORD y PIPO_JWT_SECRET
./dev.sh
```

`dev.sh` levanta el backend en `http://localhost:8080`, espera a que responda y después levanta el front en `http://localhost:3000`. `Ctrl + C` apaga los dos.

Se entra con `PIPO_ADMIN_USER` y `PIPO_ADMIN_PASSWORD` del `.env`. Ese usuario se crea solo la primera vez que arranca el backend con la base vacía; cambiar la contraseña en el `.env` después no modifica la de un usuario que ya existe.

Después de un `git pull`, conviene correr `npm install` en `frontend/` y reiniciar `./dev.sh`. Al arrancar, el backend aplica solo las migraciones de base que falten.

### Por separado

```bash
# Backend
./mvnw spring-boot:run
./mvnw test

# Front
cd frontend
npm install
npm run dev
npm test
```

## Estructura

```
proyecto_pipo/
├── src/main/java/com/proyecto/pipo/   Backend: controller, service, repository, model, dto, security, mail, config
├── src/main/resources/                Configuración y migraciones de la base (db/migration)
├── src/test/                          Tests del backend
├── frontend/                          Front en Next.js
├── docs/                              Documentación
├── dev.sh, prod.sh                    Desarrollo y producción
├── Dockerfile, docker-compose.yml     Imágenes y arranque en Docker
├── .github/workflows/ci.yml           Tests e imágenes en GitHub Actions
└── .env.example                       Modelo de las variables de entorno
```

## Trabajar en el proyecto

- La rama de producción es `main`. Se trabaja en una rama aparte y se integra con un pull request; al mergear, el CI arma las imágenes (ver [producción](docs/produccion.md)).
- Para cambiar la base se agrega una migración nueva en `src/main/resources/db/migration/`. Nunca se edita una que ya se aplicó (ver [base de datos](docs/base-de-datos.md#migraciones)).
- Si una pantalla nueva se ve rota o no responde, mirar la consola del navegador: la política de seguridad (CSP) es estricta y bloquea scripts y estilos en línea (ver [arquitectura](docs/arquitectura.md#seguridad-del-front)).
