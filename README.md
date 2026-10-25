# Pipo

Aplicación web para una fábrica de pizzas y empanadas. Por ahora cubre:

- **Productos**: alta, edición y baja de las pizzas y empanadas, con su precio.
- **Stock del día**: cuántas unidades de cada producto hay hoy y cuántas quedan.
- **Usuarios**: cualquiera pide una cuenta desde el login; confirma su mail y un administrador la acepta.
- **Recuperación de cuenta** por mail (contraseña y nombre de usuario).

Tiene un backend en Spring Boot (API REST, base SQLite) y un front en Next.js que lo consume. Los pedidos (las ventas que van restando del stock) todavía no están: el backend ya sabe descontar stock, pero no hay pantalla ni endpoint para eso.

## Índice

1. [Stack](#stack)
2. [Cómo ejecutarlo](#cómo-ejecutarlo)
3. [Configuración y variables de entorno](#configuración-y-variables-de-entorno)
4. [Estructura del proyecto](#estructura-del-proyecto)
5. [Base de datos y migraciones](#base-de-datos-y-migraciones)
6. [API](#api)
7. [Cuentas, roles y seguridad](#cuentas-roles-y-seguridad)
8. [Front](#front)
9. [Tests](#tests)
10. [Docker, CI y despliegue](#docker-ci-y-despliegue)
11. [Decisiones y límites conocidos](#decisiones-y-límites-conocidos)

## Stack

| Componente      | Valor |
|-----------------|-------|
| Backend         | Java 25, Spring Boot 4.1.1, Maven (con Maven Wrapper) |
| Base de datos   | SQLite (`data/database.db`) con Spring Data JPA / Hibernate 7, esquema por migraciones de Flyway |
| Seguridad       | Spring Security, JWT (HS256) en una cookie `HttpOnly` |
| Mails           | Spring Mail (SMTP) |
| Front           | Next.js 16 + React 19 + TypeScript, App Router, CSS Modules propios (sin librerías de UI) |
| Tests           | JUnit 5, Mockito y MockMvc (backend); Vitest y Testing Library (front) |
| Contenedores    | Docker y Docker Compose; CI en GitHub Actions |
| Group / Artifact | `com.proyecto` / `pipo` (`0.0.1-SNAPSHOT`), paquete base `com.proyecto.pipo` |

Dependencias del backend (`pom.xml`): `spring-boot-starter-webmvc`, `-validation`, `-data-jpa`, `-security`, `-security-oauth2-resource-server` (valida el JWT), `-flyway`, `-mail`; `sqlite-jdbc` y `hibernate-community-dialects` (aporta `SQLiteDialect`); `lombok` (solo compilación, requiere el `annotationProcessorPaths` ya configurado porque el JDK 23+ no procesa anotaciones por defecto). Del front (`frontend/package.json`): solo `next`, `react` y `react-dom`; todo lo demás es de desarrollo (TypeScript, ESLint, Vitest). No hay librerías de iconos ni de fuentes: los íconos son SVG propios y la tipografía es la del sistema.

## Cómo ejecutarlo

### Requisitos

- JDK 25 (`java -version` debe indicar 25).
- Node.js 20.9 o superior; el proyecto se desarrolla con la 24 LTS (con nvm: `nvm install --lts`).
- No hace falta instalar Maven: el wrapper (`mvnw` / `mvnw.cmd` en Windows) descarga Maven 3.10.0 la primera vez, con conexión a internet.

### Desarrollo: todo junto

```bash
cp .env.example .env     # completar PIPO_ADMIN_PASSWORD (8 a 72 caracteres) y PIPO_JWT_SECRET (mínimo 32)
./dev.sh
```

`dev.sh` carga el `.env`, levanta el backend (`http://localhost:8080`), **espera a que responda** (hasta 90 segundos) y recién entonces levanta el front (`http://localhost:3000`). Muestra los logs de los dos con prefijo `[back]` y `[front]`; `Ctrl + C` apaga ambos. Usa el Node de `nvm` si está instalado e instala las dependencias del front si falta `node_modules`.

Abrir `http://localhost:3000`: sin sesión redirige a `/login`. Entrar con `PIPO_ADMIN_USER` y `PIPO_ADMIN_PASSWORD` del `.env`. Ese usuario se crea solo la primera vez que arranca el backend con la base de usuarios vacía; cambiar la contraseña en el `.env` después **no** modifica la de un usuario ya creado.

Después de un `git pull` o `git merge`, correr `npm install` en `frontend/` (si alguien agregó paquetes y no se instalan, Next falla con `Module not found`) y reiniciar `./dev.sh`: al arrancar, el backend aplica las migraciones de base que falten.

### Por separado

```bash
# Backend
./mvnw spring-boot:run
./mvnw test                      # tests del backend
./mvnw clean package             # JAR en target/
java -jar target/pipo-0.0.1-SNAPSHOT.jar

# Front
cd frontend
npm install                      # solo la primera vez
npm run dev                      # http://localhost:3000
npm run build                    # build de producción
npm run lint
npm test                         # tests (Vitest)
```

Probar la API: `curl http://localhost:8080/api/ping` (responde 401 sin sesión, que ya prueba que el backend está arriba).

### Desde otro equipo

- Abrir `http://<ip-del-servidor>:3000`. El navegador llama a `/api/...` en el propio Next, que reenvía al backend (ver [Front](#front)), así que no depende de `localhost` ni de CORS.
- En desarrollo, Next bloquea hostnames desconocidos: los permitidos son `192.168.1.99` y los que se listen (separados por coma) en `PIPO_DEV_ORIGINS`, por ejemplo el de Tailscale (`allowedDevOrigins` en `frontend/next.config.ts`).
- Si algún cliente llama directo al puerto 8080, el backend acepta CORS desde `PIPO_CORS_ORIGINS`.
- Para que los links de los mails abran desde otros equipos, `PIPO_APP_URL` tiene que ser la dirección que ellos usan (ver [Mails](#mails)).

## Configuración y variables de entorno

Las variables se definen en el `.env` (no se versiona; el modelo es `.env.example`) y `dev.sh` las carga. Para Docker se usa `.env.prod` (ver [Docker](#docker-ci-y-despliegue)).

### Perfiles de Spring

| Perfil | Cuándo | Qué cambia |
|--------|--------|------------|
| `dev` | Por defecto | Carga 4 productos de ejemplo si la tabla está vacía (`DatosIniciales`), logs en `DEBUG` con el SQL de Hibernate, mails al log si no hay SMTP, y genera una contraseña de admin si no se define. |
| `prod` | `SPRING_PROFILES_ACTIVE=prod` | Sin datos de ejemplo, cookie de sesión `Secure` (solo HTTPS), logs a `logs/pipo.log` con rotación, y no arranca sin `PIPO_JWT_SECRET`. |
| `test` | Los tests | Base propia (`target/test.db`) y seguridad abierta, salvo en los tests de integración que usan el perfil `seguridad`. |

### Variables

**Backend**

| Variable | Por defecto | Uso |
|----------|-------------|-----|
| `PIPO_JWT_SECRET` | — | Clave de firma de las sesiones, mínimo 32 caracteres (`openssl rand -hex 32`). Obligatoria fuera de `dev`; en `dev` se genera una al azar y las sesiones se pierden al reiniciar. |
| `PIPO_ADMIN_USER`, `PIPO_ADMIN_PASSWORD` | `admin`, — | Primer usuario `ADMIN` (contraseña de 8 a 72 caracteres). Se crea solo si no hay usuarios. En `dev`, sin contraseña, se genera una y se muestra una vez en el log (`Usuario inicial creado`). |
| `PIPO_ADMIN_EMAIL` | — | Mail del primer ADMIN (opcional), para que pueda recuperar su contraseña. Solo se usa al crear el admin. |
| `PIPO_APP_URL` | `http://localhost:3000` | Dirección del front que llevan los links de los mails. Debe ser una dirección completa con **un solo** `http://` o `https://` al principio, sin barra final. |
| `SPRING_MAIL_HOST`, `_PORT`, `_USERNAME`, `_PASSWORD` | — | Servidor SMTP. Con Gmail: `smtp.gmail.com`, `587`, la cuenta y una **contraseña de aplicación** de 16 letras (no la de la cuenta; si tiene espacios, entre comillas simples en el `.env`). |
| `PIPO_MAIL_FROM` | usuario SMTP | Remitente que ven los usuarios. |
| `PIPO_MAIL_ESPERA` | `30s` | Espera mínima entre dos mails al mismo destinatario. |
| `PIPO_CORS_ORIGINS` | `http://localhost:3000` | Orígenes permitidos por CORS, separados por coma. |
| `PIPO_LOGIN_MAX_FALLOS_USUARIO` | `5` | Fallos de login tolerados contra una cuenta dentro de la ventana. |
| `PIPO_LOGIN_VENTANA` | `15m` | Ventana (y duración del bloqueo) del límite de login. |
| `PIPO_LOGIN_LIMITE_POR_IP`, `PIPO_LOGIN_MAX_FALLOS_IP` | `false`, `20` | Límite por dirección IP; viene apagado (ver [Límites de login](#límites-de-intentos-de-login)). |
| `PIPO_PROXIES_CONFIABLES` | solo `localhost` | Regex de las direcciones de las que se acepta `X-Forwarded-For`. `docker-compose.yml` agrega la red interna de Docker. |

**Front y Docker Compose**

| Variable | Por defecto | Uso |
|----------|-------------|-----|
| `API_URL` | `http://localhost:8080` | Dirección del backend vista desde el servidor de Next (rewrites y componentes de servidor). En Docker es argumento de build porque Next fija los rewrites al compilar. |
| `PIPO_DEV_ORIGINS` | — | Hostnames extra que pueden abrir el servidor de desarrollo, separados por coma. |
| `PIPO_TAG` | `latest` | Versión de las imágenes de Docker (`latest` o `sha-<commit>`). |
| `PIPO_FRONT_PORT` | `3100` | Puerto del front en el host (solo `127.0.0.1`). |

### Propiedades de `application.properties`

| Propiedad | Valor | Descripción |
|-----------|-------|-------------|
| `spring.datasource.url` | `jdbc:sqlite:data/database.db` | Archivo de la base; se crea solo en `data/`, relativo a donde se ejecuta la app |
| `spring.jpa.database-platform` | `SQLiteDialect` | Dialecto de Hibernate para SQLite |
| `spring.jpa.hibernate.ddl-auto` | `none` | Hibernate no toca el esquema: lo manejan las migraciones de Flyway |
| `spring.flyway.baseline-on-migrate` | `true` | Una base anterior a Flyway se marca como versión 1 sin ejecutarla |
| `spring.jpa.show-sql` | `false` | El SQL se ve por el logger en el perfil `dev` |
| `pipo.jwt.expiration` | `8h` | Duración de la sesión |
| `pipo.jwt.cookie-name` / `cookie-secure` | `pipo_token` / `false` (`true` en `prod`) | Cookie de la sesión |
| `server.forward-headers-strategy` | `native` | Cómo se lee la IP real detrás de un proxy (ver límites de login) |
| `server.error.*` | nunca | Nunca se muestran stacktraces ni mensajes internos al cliente |

## Estructura del proyecto

```
proyecto_pipo/
├── frontend/                               # Front en Next.js (App Router, src/), organizado con Atomic Design
│   └── src/
│       ├── app/                            # Páginas (rutas): / (panel), /productos (la lista de productos; cada uno abre un panel lateral para editarlo o eliminarlo), /stock, /usuarios (solo ADMIN), /login, /registro, /recuperar, /verificar y /restablecer
│       ├── components/
│       │   ├── atoms/                      # Piezas mínimas: Boton (también como enlace con href), LogoPipo, ItemMenu, Entrada,
│       │   │                               #   Selector, Etiqueta, TextoError, Aviso, BarraCarga, Chip, TextoVacio, FranjaCuadros, BotonVerClave (el ojito de la contraseña), Icono, EnlaceNavegacion
│       │   ├── molecules/                  # Combinaciones de átomos: CampoTexto, CampoSelect, Tarjeta, TarjetaDato,
│       │   │                               #   ChipTipo, MenuHamburguesa, Opcion, Contador, FilaStock, PasosCuenta (los tres pasos para tener una cuenta), TarjetaStock, ControlCantidad
│       │   ├── organisms/                  # Secciones completas: Cabecera (con la marca) y Pie, ambos como subtarjetas, MenuNavegacion (celular) y EnlacesNavegacion (desde 768px), BotonSesion,
│       │   │                               #   CuadroLogin (con su formulario), FormularioProducto, PanelProductos (la lista), FilaProducto (el recuadro tocable), PanelDeProducto y PanelDeStock (los paneles laterales, sobre PanelLateral), TableroStock,
│       │   │                               #   StockDelDia, Dashboard, UltimosProductos
│       │   └── templates/                  # Estructura de cada pantalla: PlantillaPanel (con sesión), PlantillaLogin; cada una es una tarjeta grande con las subtarjetas adentro
│       ├── styles/                         # Todo el CSS: globals.css + un .module.css por componente, en carpetas
│       │                                   #   atoms/, molecules/, organisms/ y templates/ (igual que components/)
│       ├── hooks/                          # useStock (las cantidades de stock que se editan en pantalla)
│       ├── lib/                            # formato.ts (precios y fechas), tipos.ts (etiquetas), resumen.ts (cifras del panel), permisos.ts (qué ve cada rol), navegacion.ts (opciones del menú)
│       ├── services/                       # api.ts (cambios, desde el navegador: /api/..., reenviado al backend) y servidor.ts (lecturas, desde el servidor de Next)
│       └── types/                          # Tipos TypeScript (producto.ts, usuario.ts)
├── .mvn/wrapper/maven-wrapper.properties   # Versión de Maven usada por el wrapper
├── dev.sh                                  # Levanta backend y front juntos (desarrollo)
├── prod.sh                                 # Producción: start, stop, restart, status, update y backup (ver "Producción")
├── Dockerfile, docker-compose.yml          # Imagen del backend y stack de producción (backend + front); el front tiene su propio frontend/Dockerfile
├── .github/workflows/ci.yml                # CI: tests en cada PR; en main arma las imágenes y las sube a ghcr.io
├── mvnw, mvnw.cmd                          # Scripts del Maven Wrapper (Linux/macOS y Windows)
├── pom.xml                                 # Configuración de Maven y dependencias
└── src/
    ├── main/
    │   ├── java/com/proyecto/pipo/
    │   │   ├── PipoApplication.java        # Clase principal (@SpringBootApplication)
    │   │   ├── controller/                 # C: endpoints REST (/api/**)
    │   │   │   ├── PingController.java     # GET /api/ping -> {"status":"ok"}
    │   │   │   ├── ProductoController.java # GET y POST /api/productos
    │   │   │   ├── UsuarioController.java  # /api/usuarios (solo ADMIN): aceptar, cambiar rol, eliminar
    │   │   │   └── ManejadorErrores.java   # Errores de validación -> JSON {campo: mensaje}
    │   │   ├── service/
    │   │   │   └── ProductoService.java    # Lógica de negocio de productos
    │   │   ├── dto/
    │   │   │   ├── ProductoRequest.java    # Entrada del alta, con validaciones
    │   │   │   └── ProductoResponse.java   # Salida: qué campos expone la API
    │   │   ├── repository/
    │   │   │   └── ProductoRepository.java # Acceso a la base (Spring Data JPA)
    │   │   ├── model/                      # M: entidades
    │   │   │   ├── Producto.java           # id, nombre, precio, tipo (con Lombok)
    │   │   │   └── TipoProducto.java       # PIZZA | EMPANADA
    │   │   └── config/
    │   │       ├── CorsConfig.java         # CORS para el front
    │   │       └── DatosIniciales.java     # Carga 4 productos de ejemplo si la tabla está vacía
    │   └── resources/
    │       └── application.properties      # Configuración de la aplicación
    └── test/
        └── java/com/proyecto/pipo/
            ├── PipoApplicationTests.java   # Test de carga del contexto
            └── controller/
                ├── PingControllerTests.java
                ├── ProductoControllerTests.java
                └── StockControllerTests.java
```

**Arquitectura (MVC).** El *modelo* son las entidades JPA, los repositorios y los servicios (la lógica de negocio); el *controlador* es la API REST bajo `/api` que devuelve JSON; la *vista* es el front, una aplicación aparte que consume esa API. El navegador nunca habla con el backend directo: llama a `/api/...` en el propio Next, que lo reenvía al backend (`rewrites` en `next.config.ts`).

## Base de datos y migraciones

SQLite, archivo `data/database.db` (local, fuera de git: `.gitignore` excluye `data/` y `*.db`). Para mirarlo: `sqlite3 data/database.db` o DB Browser for SQLite. SQLite tiene poca concurrencia y soporta pocos `ALTER TABLE`; si el proyecto crece se puede pasar a PostgreSQL cambiando la configuración.

### Tablas

| Tabla | Columnas principales |
|-------|----------------------|
| `producto` | `id`, `nombre` (≤100), `precio` (numeric 12,2), `tipo` (`PIZZA` o `EMPANADA`) |
| `stock_diario` | `id`, `producto_id` → `producto`, `fecha`, `cantidad_inicial`, `cantidad_disponible`; único por `(producto_id, fecha)` |
| `usuario` | `id`, `username` (único, ≤50), `email` (único, opcional para los anteriores a V3), `password_hash` (BCrypt), `rol` (`ADMIN` o `USUARIO`), `estado` (`SIN_VERIFICAR`, `PENDIENTE` o `ACTIVO`) |
| `token_usuario` | `id`, `usuario_id` → `usuario`, `tipo` (`VERIFICACION` o `RECUPERACION`), `hash` (SHA-256 del código; único), `vence_en` (milisegundos desde 1970) |

SQLite impone `NOT NULL` y los `CHECK`, pero **no** la longitud del `varchar` ni los decimales: esos límites los garantizan los `*Request` de la API.

### Migraciones (Flyway)

El esquema **no lo crea Hibernate**: lo definen archivos SQL numerados en `src/main/resources/db/migration/`.

**Se aplican solas.** Cada vez que arranca el backend, Flyway mira la tabla `flyway_schema_history` de esa base y ejecuta, en orden, solo las migraciones que faltan. No hay ningún comando que correr. Una base nueva se arma completa; una que ya existía antes de Flyway se marca como V1 y no se toca.

**Para cambiar la base** (agregar una columna, una tabla, etc.):

1. Crear un archivo nuevo en `db/migration/` con el siguiente número: `V4__producto_agregar_descripcion.sql` (dos guiones bajos después del número y el resto con guiones bajos).
2. Escribir el SQL, por ejemplo `ALTER TABLE producto ADD COLUMN descripcion VARCHAR(200);`. Para cambiar un `CHECK` SQLite no alcanza con `ALTER TABLE`: se arma la tabla nueva, se copian los datos y se renombra (ver V2 y V3).
3. Actualizar la entidad Java para que coincida.
4. Arrancar la app: la migración se aplica a la base local.
5. Commitear el `.sql` y la entidad juntos.

**Reglas**

- **Nunca editar una migración que ya se aplicó.** Flyway guarda un checksum y, si el archivo cambió, la app no arranca. Para corregir algo, crear la siguiente.
- Si dos ramas crean la misma versión, al hacer merge una se renumera.
- Si una migración falla, la app no arranca y el log dice cuál.
- Antes de desplegar migraciones en producción, copiar `database.db`.
- Los datos de ejemplo (`DatosIniciales`) no van en migraciones: se cargan por código solo en `dev`.
- Los tests arman su base (`target/test.db`) con las mismas migraciones.
- `ddl-auto` está en `none` y no en `validate` porque Hibernate valida mal contra SQLite (pide `BIGINT` y `AUTOINCREMENT` solo admite `INTEGER`).
- Las bases creadas por Hibernate antes de Flyway no tienen la clave foránea ni el único `(producto_id, fecha)` de `stock_diario`; una base nueva sí.
- Para probar una migración con datos reales: copiar la base de producción con `sqlite3 data/database.db ".backup copia.db"` (no con `cp` en caliente), usarla en local, y nunca al revés.

### Precios y SQLite

SQLite no tiene tipo decimal: la columna `precio` (`numeric`) guarda los valores con decimales como `real` (coma flotante binario). Con las validaciones actuales (hasta 10 enteros y 2 decimales) los precios se guardan y se leen sin cambios, pero **las operaciones hechas dentro de SQL** acumulan error (`sum(0.1 + 0.2)` da `0.30000000000000004`). Mientras los totales se calculen en Java con `BigDecimal` no hay problema; si hacen falta sumas exactas en SQL, hay que guardar el precio en centavos o migrar a PostgreSQL.

## API

Todo cuelga de `/api`. Los errores son JSON: de validación, `{campo: mensaje}` con estado `400` (por ejemplo `{"nombre": "El nombre es obligatorio"}`); del resto, `{"general": mensaje}`. Salvo las rutas públicas de cuenta, **todo exige sesión** (si no hay, `401 {"general": "No autenticado"}`). Las respuestas de la API llevan `Content-Security-Policy: default-src 'none'; frame-ancestors 'none'`.

### Productos y stock

| Método y ruta | Descripción |
|---------------|-------------|
| `GET /api/ping` | `{"status":"ok"}` |
| `GET /api/productos` | Lista todos los productos |
| `POST /api/productos` | Crea uno: `{"nombre": "Fugazzeta", "precio": 9500.50, "tipo": "PIZZA"}` → `201`. Nombre obligatorio (máx. 100), precio mayor a cero con hasta 2 decimales, tipo `PIZZA` o `EMPANADA` |
| `PUT /api/productos/{id}` | Modifica uno (mismo cuerpo). `404` si no existe |
| `DELETE /api/productos/{id}` | Lo elimina (y su stock) → `204`. `404` si no existe |
| `GET /api/stock` | Todos los productos con su stock **de hoy** (`fecha`, `cantidadInicial`, `cantidadDisponible`; 0 si no se cargó) |
| `PUT /api/stock` | `{"items": [{"productoId": 1, "cantidad": 20}]}`: fija lo cargado hoy de **cada producto indicado** (los demás no se tocan; se puede mandar uno solo). Lo ya vendido se conserva: `disponible = cantidad − vendido`. `400` si la cantidad es menor a lo vendido o supera 10000; `404` si el producto no existe |
| `POST /api/stock/copiar-ayer` | Copia a hoy las cantidades del último día con stock cargado. `404` si no hay ninguno |

La fecha del stock la pone el servidor (`LocalDate.now()`), nunca el cliente, y viaja en cada ítem para que el front la muestre tal cual. El descuento por ventas (`StockService.descontar`) es atómico y no baja de cero, pero todavía no tiene endpoint.

### Cuenta y usuarios

Ver [Cuentas, roles y seguridad](#cuentas-roles-y-seguridad): `POST /api/auth/{login, registro, verificar-mail, olvide-clave, olvide-usuario, restablecer-clave, logout}`, `GET /api/auth/me` y, solo para ADMIN, `/api/usuarios`.

## Cuentas, roles y seguridad

### Sesión

El login devuelve un JWT (HS256) en una cookie `pipo_token` con `HttpOnly` y `SameSite=Strict`: el JavaScript del front no la ve. Dura 8 horas. En `prod` la cookie es `Secure` (solo viaja por HTTPS). La API no guarda sesión en el servidor.

| Endpoint | Descripción |
|----------|-------------|
| `POST /api/auth/login` | Recibe `{username, password}`, responde `{username, rol}` y crea la cookie. Ver límites de intentos |
| `POST /api/auth/logout` | Borra la cookie (no exige sesión: con una vencida también hay que poder salir) |
| `GET /api/auth/me` | El usuario logueado, con el rol que tiene en la base ahora |
| `POST /api/auth/registro` | Pública. `{username, email, password}` (usuario de 3 a 50 caracteres con letras, números, `.`, `-` o `_`; mail válido; contraseña de 8 a 72). Crea una cuenta `SIN_VERIFICAR` con rol USUARIO (`201`) y manda el mail de confirmación; si no se puede mandar, no queda nada guardado (`503`). `409` si el usuario o el mail ya existen; `429` si hay demasiadas solicitudes sin responder o se pidió otro mail hace menos de 30 segundos |
| `POST /api/auth/verificar-mail` | Pública. `{token}` del link del mail: la cuenta pasa a `PENDIENTE` |
| `POST /api/auth/olvide-clave` | Pública. `{email}`: si hay una cuenta confirmada con ese mail, manda un link para elegir otra contraseña. Responde siempre `202` |
| `POST /api/auth/olvide-usuario` | Pública. `{email}`: manda el nombre de usuario. Responde siempre `202` |
| `POST /api/auth/restablecer-clave` | Pública. `{token, password}`: cambia la contraseña y gasta el link y cualquier otro pendiente |

### Roles y estados

Hay dos roles: `ADMIN` (ve todo y además gestiona los usuarios) y `USUARIO` (productos y stock, sin la parte de usuarios). El alta tiene tres pasos:

1. La persona se registra desde el login con usuario, mail y contraseña → `SIN_VERIFICAR`.
2. Confirma su mail con el link que le llega → `PENDIENTE`: ahora es lo que ve el administrador.
3. Un administrador la acepta y le da un rol → `ACTIVO`.

Mientras no esté `ACTIVO` no puede entrar: el login responde `403` con el motivo, pero solo si la contraseña era correcta (para no confirmar que el usuario existe). Se entra siempre con usuario y contraseña; el mail sirve para confirmar y recuperar la cuenta. El primer ADMIN se crea con el `.env`.

**El rol y el acceso se leen de la base en cada petición, no del token:** si un administrador cambia el rol de alguien o lo elimina, vale al instante, aunque esa persona tenga una cookie de 8 horas sin vencer.

### Administración de usuarios (solo ADMIN)

Todo `/api/usuarios` responde `403` a quien no es ADMIN.

| Endpoint | Descripción |
|----------|-------------|
| `GET /api/usuarios` | Todos los usuarios con su mail y estado, en el orden en que se atienden: primero los `PENDIENTE`, después los `SIN_VERIFICAR` (con `venceEn`, cuándo vence su link) y al final los `ACTIVO` |
| `POST /api/usuarios/{id}/aceptar` | `{rol}`: acepta una solicitud pendiente. No se puede aceptar a quien no confirmó su mail |
| `PUT /api/usuarios/{id}/rol` | `{rol}`: cambia el rol de un usuario activo. Nadie puede cambiarse el propio, así que siempre queda al menos un ADMIN |
| `DELETE /api/usuarios/{id}` | Elimina un usuario, rechaza una solicitud o descarta un mail sin confirmar. Nadie puede eliminarse a sí mismo |

### Mails

`PIPO_APP_URL` es la dirección que llevan los links y `SPRING_MAIL_*` configuran el servidor SMTP (ver `.env.example`). Sin SMTP, en `dev` los mails salen por el log del backend con el link para copiar, y en los demás perfiles el registro falla en vez de escribir los links en el log.

- Los links llevan un código al azar de un solo uso; en la base solo queda su hash (SHA-256), así que con la base a la vista no se puede armar un link válido.
- **Duración:** el de confirmar el mail, 24 horas; el de cambiar la contraseña, 1 hora. Generar uno nuevo anula el anterior.
- Un mismo mail recibe como máximo un mail cada 30 segundos (`PIPO_MAIL_ESPERA`).
- Los pedidos de recuperación responden igual exista o no el mail y se envían en segundo plano, para que no se pueda averiguar qué mails están registrados ni por la respuesta ni por lo que tarda.
- Quien nunca confirmó el mail puede volver a registrarse con el mismo usuario; las cuentas sin confirmar cuyo link venció se borran la próxima vez que alguien se registra. Hay un tope de 50 solicitudes pendientes y 200 sin confirmar.
- Los usuarios anteriores a pedir el mail (y el admin, si no define `PIPO_ADMIN_EMAIL`) no tienen mail y, por ahora, no pueden recuperar la cuenta por esta vía.
- Para que no caigan en spam: usar un dominio con `https` en `PIPO_APP_URL` (los dominios `*.ts.net` y los links `http` o `localhost` tienen mala reputación), pedirles a los destinatarios que marquen el primer mail como «No es spam», y verificar en Gmail («Mostrar original») que SPF y DKIM digan PASS.

### Límites de intentos de login

Una ventana móvil por usuario: por defecto 5 fallos en 15 minutos (`PIPO_LOGIN_MAX_FALLOS_USUARIO`, `PIPO_LOGIN_VENTANA`). Superado el límite, el login responde `429` con la cabecera `Retry-After` (segundos) y «Probá de nuevo en N minutos», **incluso con la contraseña correcta**. Entrar bien borra los fallos de ese usuario; un usuario inexistente también cuenta (así no se averigua cuáles existen). Los contadores viven en memoria: se reinician con el backend.

**Abrir el front desde otro equipo** (desarrollo): usar `http://<ip-del-servidor>:3000`. En modo desarrollo Next.js bloquea hostnames desconocidos: `frontend/next.config.ts` permite la IP de la LAN (`192.168.1.99`) y los hostnames que se listen en la variable `PIPO_DEV_ORIGINS` del `.env` (separados por coma, por ejemplo el de Tailscale Funnel).

### Content-Security-Policy y cabeceras

## Producción

Producción corre en Docker con las imágenes que arma el CI, y se publica con Tailscale Funnel. Todo se maneja con `prod.sh`
(equivalente de `dev.sh`), que se corre con `sudo` desde el checkout de producción, el que tiene el `.env.prod`:

```bash
sudo ./prod.sh start          # prende la app (puerto 3100, solo local) y publica la URL
sudo ./prod.sh stop           # corta la URL y apaga la app; la base se conserva
sudo ./prod.sh restart
sudo ./prod.sh status         # contenedores, Funnel, respuesta de la URL y último respaldo
sudo ./prod.sh update         # respaldo + imágenes nuevas + reinicio; si no arrancan, vuelve a la versión anterior
sudo ./prod.sh update sha-<commit>   # una versión puntual (también para volver atrás)
sudo ./prod.sh backup         # respaldo de la base ahora (guarda los últimos 10 en ~/respaldos-pipo)
```

**Flujo:** se trabaja en una rama (`santiago`) y se abre un PR a `main`; el CI corre los tests (backend y front). Al mergear, el CI
arma las imágenes `proyecto_pipo-backend` y `proyecto_pipo-frontend` con las etiquetas `latest` y `sha-<commit>` y las sube a
`ghcr.io`. En la PC de producción: `sudo ./prod.sh update`.

- **Imágenes:** el `Dockerfile` (backend) y `frontend/Dockerfile` compilan dentro del build; la imagen final solo trae el JRE o Node y corre sin root.
  Para compilar en la propia PC en vez de bajar las imágenes: `docker compose up -d --build`.
- **`.env.prod`:** secretos de producción (no se versiona; ver `.env.example`): `PIPO_ADMIN_*`, `PIPO_JWT_SECRET`, `PIPO_APP_URL`
  (la URL pública, que `prod.sh` usa para comprobar el estado), `PIPO_CORS_ORIGINS` y `SPRING_MAIL_*`. Opcionales: `PIPO_FRONT_PORT` (3100) y `PIPO_TAG` (para fijar una versión).
- **Datos:** la base SQLite y los logs viven en volúmenes de Docker (`pipo-data`, `pipo-logs`). **Nunca** usar `docker compose down -v`: borra la base.
- **ghcr.io:** el repo es privado, así que la PC necesita `sudo docker login ghcr.io` con un token con permiso `read:packages` (vence: renovarlo).
- **Front:** Next fija el destino de `/api` (`API_URL`) al compilar, por eso es un argumento de build en `frontend/Dockerfile` y `docker-compose.yml`.
- El backend en `prod` exige HTTPS (cookie `Secure`) y no carga datos de ejemplo.

## Autenticación

En los tests, el perfil `test` deja la API abierta para no complicar los demás tests; los de seguridad usan el perfil `seguridad`, que activa la cadena de filtros real (`SecurityConfig`).

## Front

Next.js (App Router, `frontend/src/`), organizado con **Atomic Design**: los **átomos** son las piezas mínimas, las **moléculas** los combinan, los **organismos** son secciones completas, las **plantillas** definen la estructura de una pantalla y las **páginas** (`src/app/`) juntan una plantilla con sus organismos. Un componente solo usa componentes del mismo nivel o de uno inferior.

**Estilos.** Todo el CSS vive en `src/styles/`, con las mismas carpetas que `components/`. `globals.css` tiene las variables de diseño (colores, márgenes, radios) y la base del documento; cada componente tiene su `Componente.module.css` y lo importa con `import styles from "@/styles/atoms/Chip.module.css"`. Cualquier componente puede reutilizar el módulo de otro.

**Responsive (mobile first).** Los estilos base son para el celular y se amplían con `min-width` en tres puntos: 480px (celulares grandes), 768px (tablets: aparecen los enlaces de la cabecera en lugar de la hamburguesa) y 1024px (computadoras). Los botones son más altos en pantallas táctiles y los campos usan texto de 16px para que el iPhone no haga zoom.

**Cómo se cargan los datos.** Las pantallas son componentes de servidor: el servidor de Next pide los datos al backend (`services/servidor.ts`, reenviando la cookie de sesión) y el HTML llega ya con ellos; mientras tanto se ve la tarjeta con una barra de carga (`Suspense`). Para cambiar algo (guardar, eliminar, cerrar sesión) los componentes de cliente usan `services/api.ts` desde el navegador. Si el backend no responde, `app/error.tsx` muestra un aviso con un botón para reintentar.

### Pantallas

- **Login** (`/login`) con ojito para ver la contraseña, y enlaces a `/registro` y `/recuperar`.
- **Registro** (`/registro`): usuario, mail y contraseña (dos veces). Muestra los tres pasos para tener una cuenta (`PasosCuenta`).
- **Confirmar mail** (`/verificar?token=…`): confirma con un botón y no al abrir la página, porque algunos programas de mail abren los links solos y gastarían el código. Muestra en qué paso está.
- **Recuperar** (`/recuperar`): cambiar la contraseña o recordar el usuario con el mail; **restablecer** (`/restablecer?token=…`): elegir la contraseña nueva.
- **Panel** (`/`): cifras de productos, los últimos cargados, acceso al stock y (ADMIN) a los usuarios con el aviso de cuántas solicitudes esperan.
- **Productos** (`/productos`): la lista como recuadros (nombre, tipo, precio). Al tocar uno se abre desde la derecha un panel lateral con solo ese producto: sus datos para editar («Guardar cambios») y «Eliminar producto» con confirmación. «Agregar producto» abre el mismo panel vacío. Un aviso cuenta lo último que se hizo. No muestra nada del stock. Los links viejos (`/productos/lista`, `/nuevo`, `/editar`, `/eliminar`) redirigen a `/productos`.
- **Stock** (`/stock`): un tablero con una tarjeta por producto (pizzas y empanadas, agrupadas). El número grande es lo que queda hoy, con «quedan de N» y una barra que se vacía con las ventas; el color avisa: verde bien, amarillo queda poco (20 % o menos), rojo agotado, gris punteado sin cargar. Arriba, cuánto queda en total de cada tipo. Sin nada cargado invita a «Copiar el de ayer» (con stock ya cargado, el botón pide confirmación porque reemplaza lo de hoy). Al tocar una tarjeta se abre el mismo panel lateral: un número grande que se escribe (con el teclado numérico del celular) o se arma con `−`, `+` y atajos (pizzas +1, +5, +10; empanadas +6, +12, +24, o sea media docena, docena y dos docenas), con «van a quedar N». «Guardar» guarda **solo ese producto**; «Guardar y seguir con …» guarda y pasa al próximo sin cerrar el panel, para cargar el día de corrido; «Marcar agotado» deja lo cargado igual a lo vendido. No se puede cargar menos de lo ya vendido. Las cantidades de los atajos se cambian en `lib/stock.ts`.
- **Usuarios** (`/usuarios`, solo ADMIN): tres listas: *Esperan tu aceptación* (aceptar con un rol o rechazar), *Mails enviados sin confirmar* (con el mail y cuánto falta para que venza el link; se pueden descartar) y *Usuarios validados* (cambiar el rol o eliminar).

El panel lateral (`PanelLateral`) es un `<dialog>` modal que comparten Productos y Stock: se cierra con la X, con Escape o tocando el fondo oscuro, el foco no se escapa a la página de atrás, y en el celular ocupa toda la pantalla. Con «reducir movimiento» activado en el sistema, no hay animaciones.

### Navegación y roles

Hasta 768px el menú es una hamburguesa con un panel de opciones con íconos; desde 768px son enlaces en la cabecera. En los dos casos se marca la pantalla actual. Cualquier usuario ve Inicio, Productos y Stock; **Usuarios** (`lib/permisos.ts`, `lib/navegacion.ts`) solo ADMIN. El front oculta la pestaña y redirige, pero la barrera real es el backend (`403`). Solo `/login`, `/registro`, `/recuperar`, `/verificar` y `/restablecer` se abren sin sesión: `src/proxy.ts` manda al login si no hay cookie (chequeo optimista: el backend es quien valida el token) y `services/api.ts` vuelve al login ante cualquier `401`.

### Seguridad del front: CSP

Cada pantalla sale con una Content-Security-Policy (`lib/csp.ts`, puesta por `proxy.ts`):

- Los scripts y estilos solo corren si traen el **nonce** de ese pedido (un código al azar que Next le pone solo a lo suyo), así que un `<script>` inyectado no se ejecuta.
- `connect-src`, `form-action`, `img-src` y `font-src` quedan en el propio sitio: un script no podría mandar datos afuera.
- No se permiten plugins (`object-src 'none'`), ni un `<base>` ajeno, ni meter Pipo en un iframe (`frame-ancestors 'none'`).
- En desarrollo se abre `unsafe-eval` y los estilos en línea, que Next necesita para recargar; en producción no.

Tiene un costo: el nonce obliga a que **todas las páginas se armen en cada pedido** (`await connection()` en el layout), por eso el proyecto no usa `cacheComponents` ni prerenderizado parcial (son incompatibles con nonces). Tampoco se pueden usar estilos en línea (`style={{…}}`) ni `dangerouslySetInnerHTML`; la barra de stock usa `<progress>` por eso. Un CSP más simple (`script-src 'self'`) rompe la app: cada página trae scripts en línea con los datos de React. **Si una pantalla nueva se ve rota o no responde, mirar primero la consola del navegador por bloqueos de CSP.**

`next.config.ts` agrega además las cabeceras HSTS, `X-Content-Type-Options`, `X-Frame-Options`, `Referrer-Policy` y `Permissions-Policy`, y `poweredByHeader: false`.

## Tests

```bash
./mvnw test                  # backend
cd frontend && npm test      # front (Vitest)
cd frontend && npm run lint
```

**Backend.** Validaciones (`*RequestTests`), lógica de servicios con repositorios simulados y sin levantar Spring (`*ServiceTests`), restricciones de las tablas y repositorios con `@DataJpaTest`, y tests de integración con `MockMvc`. Los que prueban seguridad (`AuthControllerTests`, `UsuarioControllerTests`, `LimiteDeLoginControllerTests`) usan el perfil `seguridad` —con la cadena de filtros, la cookie y el JWT reales— y cada uno su propia base (`target/test-*.db`); `CorreoEspia` reemplaza al envío de mails para leer los links. `MigracionUsuariosTests` prueba las migraciones V2 y V3 con datos viejos. Los tests usan su propia base (`target/test.db`, definida en `src/test/resources/config/application.properties`) para no tocar `data/database.db`.

**Front.** Un `*.test.ts(x)` junto a cada archivo: lógica pura (`lib/`), las llamadas de `services/api.ts` con `fetch` simulado, los hooks y los componentes con interacción (paneles de producto y stock, formularios de cuenta, lista de usuarios), y `proxy.ts` (nonce distinto por pedido, redirecciones, CSP).

## Docker, CI y despliegue

- `Dockerfile` (backend) y `frontend/Dockerfile` arman las imágenes compilando adentro; el front usa la salida `standalone` de Next. `API_URL` es argumento de build.
- `docker-compose.yml` levanta backend y front. Los secretos van en `.env.prod` (no se versiona; modelo en `.env.example`). El backend no publica puertos: solo el front lo alcanza por la red interna, y el front solo escucha en `127.0.0.1` (la entrada pública va por Tailscale Funnel o un proxy con HTTPS). Con imágenes del CI: `docker compose pull && docker compose up -d`; compilando acá: `docker compose up -d --build`. `PIPO_TAG` elige la versión (`latest` o `sha-<commit>`), por ejemplo para volver atrás.
- `.github/workflows/ci.yml`: en cada push y PR corre los tests del backend (`./mvnw verify`) y del front (`npm ci`, lint, tests y build); al integrar en `main`, con todo en verde, arma y sube las imágenes a `ghcr.io`.
- Al desplegar con HTTPS hay que poner `PIPO_APP_URL` con la dirección real, `SPRING_PROFILES_ACTIVE=prod` (ya viene en las imágenes), `PIPO_JWT_SECRET`, `PIPO_ADMIN_PASSWORD` para el primer arranque y el SMTP. Hacer una copia de `data/database.db` antes de cada despliegue que traiga migraciones.

## Decisiones y límites conocidos

- **Control de versiones.** Rama principal: `main`. `.gitignore` excluye `target/`, `data/`, `*.db`, `.env*` (salvo `.env.example`), `logs/` y los archivos de IDEs. `.gitattributes` normaliza los finales de línea de los scripts del wrapper.
- **Bloqueo por usuario.** Bloquea a la cuenta, no a quien ataca: alguien que sepa un nombre de usuario puede dejarlo 15 minutos sin poder entrar con 5 intentos fallidos. Es el costo de este tipo de bloqueo.
- **Sin recuperación para cuentas sin mail.** Los usuarios anteriores al mail (y el admin sin `PIPO_ADMIN_EMAIL`) no pueden recuperar la contraseña por mail, y no hay pantalla para cambiar la contraseña estando logueado.
- **Cambiar la contraseña no cierra sesiones.** Las sesiones abiertas siguen vivas hasta que vencen (8 horas), aunque la contraseña se cambie por recuperación.
- **Rechazar equivale a eliminar.** No queda registro de las solicitudes rechazadas.
- **Sin pedidos todavía.** El stock hoy solo se carga; las barras y los avisos de «queda poco» empiezan a moverse cuando exista la pantalla de pedidos (el backend ya descuenta con `StockService.descontar`).
- **Tipos del front a mano.** `frontend/src/types/` se mantiene manualmente; una mejora posible es generarlos desde el backend (`springdoc-openapi` + `openapi-typescript`).
- **Metadatos del `pom.xml`** (`name`, `description`, `url`, `licenses`, `developers`, `scm`) sin completar.
