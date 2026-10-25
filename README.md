# Pipo

Aplicación base construida con Spring Boot (generada con Spring Initializr). Por ahora contiene únicamente la estructura inicial del proyecto y su configuración.

## Stack y versiones

| Componente         | Valor                                   |
|--------------------|-----------------------------------------|
| Lenguaje           | Java 25                                 |
| Framework          | Spring Boot 4.1.1                       |
| Gestor de build    | Maven (vía Maven Wrapper, Maven 3.10.0) |
| Empaquetado        | JAR                                     |
| Group ID           | `com.proyecto`                          |
| Artifact ID        | `pipo`                                  |
| Versión            | `0.0.1-SNAPSHOT`                        |
| Paquete base       | `com.proyecto.pipo`                     |
| Base de datos      | SQLite (archivo `data/database.db`) con Spring Data JPA / Hibernate 7 |
| Front              | Next.js 16 + React 19 + TypeScript (npm) |
| Estilos            | CSS Modules propios (sin librerías), responsive, en `frontend/src/styles/` |
| Node.js            | 24 LTS (mínimo 20.9), instalado con nvm |

## Dependencias

- `spring-boot-starter-webmvc`: Spring MVC + Tomcat embebido, para exponer la API REST.
- `spring-boot-starter-validation`: validaciones con anotaciones (`@NotBlank`, `@Positive`, etc.).
- `spring-boot-starter-webmvc-test` (scope `test`): JUnit, Mockito, AssertJ y `MockMvc` para testear controllers.
- `spring-boot-starter-data-jpa`: JPA + Hibernate para persistir entidades.
- `sqlite-jdbc` (runtime): driver JDBC de SQLite.
- `hibernate-community-dialects`: aporta `SQLiteDialect`, que Hibernate no trae en su núcleo.
- `spring-boot-starter-security`: Spring Security, protege la API (ver la sección Autenticación).
- `spring-boot-starter-security-oauth2-resource-server`: firma y valida los JWT (Nimbus); el token viaja en una cookie.
- `spring-boot-starter-flyway`: migraciones de la base (ver la sección Migraciones de la base).
- `spring-boot-starter-mail`: envío de los mails de confirmación y de recuperación por SMTP (ver la sección Autenticación).
- `lombok` (solo compilación): genera getters, setters y constructores con anotaciones (`@Data`, `@NoArgsConstructor`, `@AllArgsConstructor`, `@RequiredArgsConstructor`). Requiere el `annotationProcessorPaths` configurado en `maven-compiler-plugin` (JDK 23+ no procesa anotaciones por defecto) y queda excluido del JAR final.

Plugins de build:

- `spring-boot-maven-plugin`: permite ejecutar la app con `spring-boot:run` y generar el JAR ejecutable.

Front (`frontend/package.json`, se instalan con `npm install` dentro de `frontend/`):

- `next`, `react`, `react-dom`: el framework y la librería de interfaz.
- `@fontsource-variable/bricolage-grotesque` y `@fontsource-variable/figtree`: tipografías (títulos y texto), servidas desde la propia app sin pedirlas a Google.
- `material-icons`: iconos de Material Design.

Después de traer cambios con `git pull` o `git merge`, correr `npm install` en `frontend/`: si alguien agregó paquetes y no se instalan, Next falla con `Module not found`.

## Requisitos previos

- JDK 25 instalado (`java -version` debe indicar 25).
- No hace falta instalar Maven: el proyecto incluye el wrapper (`mvnw` / `mvnw.cmd`), que descarga Maven 3.10.0 automáticamente la primera vez (requiere conexión a internet).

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

Hay tests de validación (`ProductoRequestTests`, límites del `POST` en `ProductoControllerTests`), de lógica del servicio con el repositorio simulado (`ProductoServiceTests`, sin levantar Spring) y de las restricciones de la tabla con `@DataJpaTest` (`RestriccionesProductoTests`). Del stock diario: `StockServiceTests` (carga, recarga conservando lo vendido, copiar el día anterior y descontar), `StockDiarioRepositoryTests` (el descuento atómico no baja de cero y no hay dos filas del mismo producto en un día) y `StockControllerTests` (`GET`/`PUT /api/stock`, `POST /api/stock/copiar-ayer` y sus errores). SQLite impone `NOT NULL` y el `CHECK` del tipo, pero **no** la longitud del `varchar(100)` ni los decimales: esos límites los garantiza `ProductoRequest`.

Los tests usan su propia base (`target/test.db`, definida en `src/test/resources/config/application.properties`) para no tocar `data/database.db`.

## Configuración de la aplicación

Archivo: `src/main/resources/application.properties`

| Propiedad                 | Valor  | Descripción                  |
|---------------------------|--------|------------------------------|
| `spring.application.name` | `pipo` | Nombre de la aplicación      |
| `pipo.cors.allowed-origins` | `http://localhost:3000` | Origen(es) del front autorizados por CORS (Next.js), separados por coma |
| `spring.datasource.url` | `jdbc:sqlite:data/database.db` | Archivo de la base (se crea solo en `data/`, relativo a donde se ejecuta la app) |
| `spring.datasource.driver-class-name` | `org.sqlite.JDBC` | Driver de SQLite |
| `spring.jpa.database-platform` | `SQLiteDialect` | Dialecto de Hibernate para SQLite |
| `spring.jpa.hibernate.ddl-auto` | `none` | Hibernate no toca el esquema: lo manejan las migraciones de Flyway |
| `spring.flyway.baseline-on-migrate` | `true` | Una base que ya existía antes de Flyway se marca como versión 1 sin ejecutarla |
| `spring.jpa.show-sql` | `true` | Muestra en consola el SQL que se ejecuta |

No hay configurados aún puertos personalizados, perfiles ni variables de entorno; se usan los valores por defecto de Spring Boot.

**Base de datos:** el archivo `data/database.db` es local y no se versiona (está en `.gitignore`). Para inspeccionarlo: `sqlite3 data/database.db` o DB Browser for SQLite. SQLite tiene poca concurrencia y soporta pocos `ALTER TABLE`; si el proyecto crece se puede migrar a PostgreSQL cambiando la configuración.

## Migraciones de la base (Flyway)

El esquema (tablas y columnas) **no lo crea Hibernate**: lo definen archivos SQL numerados en `src/main/resources/db/migration/` (`V1__esquema_inicial.sql`, `V2__...`, etc.).

**Se aplican solas.** Cada vez que arranca el backend, Flyway mira la tabla `flyway_schema_history` de esa base y ejecuta, en orden, solo las migraciones que faltan. No hay ningún comando que correr. Una base nueva se arma completa; una que ya existía antes de Flyway se marca como V1 y no se toca.

**Para cambiar la base** (agregar una columna, una tabla, etc.):

1. Crear un archivo nuevo en `db/migration/` con el siguiente número: `V2__producto_agregar_descripcion.sql`. Dos guiones bajos después del número, y el resto con guiones bajos en vez de espacios.
2. Escribir el SQL, por ejemplo `ALTER TABLE producto ADD COLUMN descripcion VARCHAR(200);`.
3. Actualizar la entidad Java para que coincida (`Producto.java`).
4. Arrancar la app: la migración se aplica a tu base local.
5. Hacer commit del `.sql` y de la entidad juntos.

**Reglas**

- **Nunca editar una migración que ya se aplicó** (ni siquiera la `V1`). Flyway guarda un checksum y, si el archivo cambió, la app no arranca. Para corregir algo, crear la siguiente.
- Si dos ramas crean la misma versión (dos `V2`), al hacer merge una se renumera.
- Si una migración falla, la app no arranca y el log dice cuál. Se corrige el SQL (si falló antes de aplicarse) o se crea una nueva.
- Antes de desplegar migraciones en producción, hacer una copia de `database.db`.
- Los datos de ejemplo (`DatosIniciales`) no van en migraciones: se cargan por código solo en el perfil `dev`.

**Detalles**

- Los tests arman su base (`target/test.db`) con las mismas migraciones.
- `ddl-auto` está en `none` y no en `validate` porque Hibernate valida mal contra SQLite (pide `BIGINT` y `AUTOINCREMENT` solo admite `INTEGER`).
- Las bases creadas por Hibernate antes de Flyway no tienen la clave foránea ni el único `(producto_id, fecha)` de `stock_diario`; una base nueva sí. Si se quiere igualar, se hace con una migración.
- Para probar una migración con datos reales: copiar la base de producción con `sqlite3 data/database.db ".backup copia.db"` (no con `cp` en caliente), usarla en local y nunca al revés.

## Arquitectura (MVC)

- **Modelo** (`model/`, `repository/`, `service/`): entidad `Producto` (nombre, precio, tipo PIZZA/EMPANADA) persistida en SQLite.
- **Controlador** (`controller/`): API REST que devuelve JSON bajo `/api`.
- **Vista**: front en Next.js (React) dentro de `frontend/`, como aplicación aparte que consume la API. El navegador llama a `/api/...` en el propio Next.js, que reenvía el pedido al backend (`rewrites` en `frontend/next.config.ts`). Por eso el front funciona desde cualquier equipo de la red sin depender de `localhost` ni de CORS. El backend igual permite CORS desde `pipo.cors.allowed-origins` por si algún cliente llama directo al puerto 8080.

## Cómo ejecutar

### Primera vez (con login)

```bash
cp .env.example .env     # completar PIPO_ADMIN_PASSWORD (8 a 72 caracteres) y PIPO_JWT_SECRET (mínimo 32)
./dev.sh
```

Abrir `http://localhost:3000`: sin sesión redirige a `/login`; con sesión abre el panel de inicio (`/`), y la gestión de productos está en `/productos`. Entrar con `PIPO_ADMIN_USER` y `PIPO_ADMIN_PASSWORD` del `.env`. El usuario se crea solo la primera vez que arranca el backend con la base vacía de usuarios; cambiar la contraseña en el `.env` después **no** modifica la de un usuario ya creado. El `.env` no se sube a git. Desde otro equipo de la red, agregar su dirección a `PIPO_CORS_ORIGINS` (por ejemplo `http://192.168.1.50:3000`); en desarrollo, Next también la tiene que permitir con `allowedDevOrigins` en `frontend/next.config.ts` (no viene configurada).

### Todo junto (backend + front)

```bash
./dev.sh
```

Levanta el backend en `http://localhost:8080` y el front en `http://localhost:3000`, mostrando los logs de ambos con prefijo `[back]` / `[front]`. `Ctrl + C` apaga los dos. Usa Node de `nvm` si está instalado.

### Por separado

```bash
# Ejecutar la aplicación
./mvnw spring-boot:run

# Ejecutar los tests
./mvnw test

# Compilar y generar el JAR en target/
./mvnw clean package
java -jar target/pipo-0.0.1-SNAPSHOT.jar
```

La API queda en `http://localhost:8080`; probar con `curl http://localhost:8080/api/ping`.

### Front (Next.js)

Organización (Atomic Design): los componentes se arman de abajo hacia arriba. Los **átomos** son las piezas mínimas, las **moléculas** combinan átomos, los **organismos** son secciones completas, las **plantillas** definen la estructura de una pantalla y las **páginas** (`src/app/`) juntan una plantilla con sus organismos. Un componente solo usa componentes del mismo nivel o de uno inferior.

Estilos: todo el CSS vive en `frontend/src/styles/`, separado de los componentes y con las mismas carpetas (`atoms/`, `molecules/`, `organisms/`, `templates/`). `globals.css` tiene las variables de diseño (colores, márgenes, radio) y la base del documento; cada componente tiene su `Componente.module.css` y lo importa con `import styles from "@/styles/atoms/Chip.module.css"`. Cualquier componente puede reutilizar el módulo de otro.

Responsive (mobile first): los estilos base son para el celular y se amplían con media queries `min-width` en tres puntos de corte: 480px (celulares grandes), 768px (tablets) y 1024px (computadoras). Por ejemplo: el margen de la página crece con la pantalla; las opciones de Productos van apiladas y desde 640px de a dos; las cifras del panel van de dos en dos y desde 768px en una fila; los botones son más altos en pantallas táctiles y los campos usan texto de 16px para que el iPhone no haga zoom.

Requiere Node 20.9 o superior (ver `node -v`; con nvm: `nvm install --lts`).

```bash
cd frontend
npm install      # solo la primera vez
npm run dev      # http://localhost:3000
npm run build    # build de producción
npm run lint
npm test         # tests (Vitest)
```

**Productos:** `/productos` es una sola pantalla con la lista de productos como recuadros (nombre, tipo y precio). Al tocar uno se abre desde la derecha un panel lateral con solo ese producto: sus datos para editar («Guardar cambios») y abajo «Eliminar producto», que pide confirmación. El botón «Agregar producto» abre el mismo panel vacío. El panel es un `<dialog>` modal: se cierra con la X, con Escape o tocando el fondo oscuro, y en el celular ocupa toda la pantalla. Un aviso cuenta lo último que se hizo. Esta pantalla no muestra nada del stock. Los links viejos (`/productos/lista`, `/nuevo`, `/editar`, `/eliminar`) redirigen a `/productos`.

**Stock:** `/stock` es un tablero con una tarjeta por producto (pizzas y empanadas, agrupadas): el número grande es lo que queda hoy, con «quedan de N» y una barra que se vacía con las ventas. El color avisa de un vistazo: verde bien, amarillo queda poco (20 % o menos), rojo agotado, gris punteado sin cargar. Arriba, cuánto queda en total de pizzas y de empanadas. Sin nada cargado, la pantalla invita a «Copiar el de ayer» (con stock ya cargado, el botón pide confirmación porque reemplaza lo de hoy). Al tocar una tarjeta se abre el mismo panel lateral de Productos: un número grande que se escribe (teclado numérico del celular) o se arma con `−`/`+` y atajos (pizzas +1, +5, +10; empanadas +6, +12, +24, o sea media docena, docena y dos docenas), con «van a quedar N». «Guardar» guarda **solo ese producto**; «Guardar y seguir con …» guarda y pasa al próximo sin cerrar el panel, para cargar el día de corrido; «Marcar agotado» deja lo cargado igual a lo vendido. No se puede cargar menos de lo ya vendido. No hay un «guardar todo» ni cambios pendientes que perder.

**Cómo se cargan los datos:** las pantallas son componentes de servidor. El servidor de Next pide los datos al backend (`services/servidor.ts`, reenviando la cookie de sesión) y el HTML llega ya con ellos; mientras tanto se ve la tarjeta con una barra de carga (`Suspense`). Para cambiar algo (guardar un producto, el stock, cerrar sesión) los componentes de cliente usan `services/api.ts` desde el navegador. Si el backend no responde, `app/error.tsx` muestra el aviso con un botón para reintentar.

**Roles:** cualquier usuario ve el inicio, productos y stock; la pestaña y la pantalla de usuarios (`/usuarios`) son solo para ADMIN (`lib/permisos.ts`). El front las oculta y redirige, pero la barrera real es el backend (403 en `/api/usuarios`). Desde el login se llega a `/registro` (pedir una cuenta) y a `/recuperar` (cambiar la contraseña o recordar el usuario con el mail); los links de los mails abren `/verificar` y `/restablecer`. Esas pantallas y `/login` son las únicas que se abren sin sesión (`proxy.ts`).

**Tests del front:** `npm test` corre Vitest (`*.test.ts` junto a cada archivo): formato, resumen, permisos, las llamadas de `api.ts` con `fetch` simulado y el hook `useStock`.

Levantar también el backend para que el front pueda consumir la API.

**Variables del front**

| Variable  | Por defecto             | Uso |
|-----------|-------------------------|-----|
| `API_URL` | `http://localhost:8080` | Dirección del backend vista desde el servidor de Next (proxy y componentes de servidor). Cambiarla si el backend corre en otra máquina. |

**Abrir el front desde otro equipo** (desarrollo): usar `http://<ip-del-servidor>:3000`. En modo desarrollo Next.js bloquea hostnames desconocidos: `frontend/next.config.ts` permite la IP de la LAN (`192.168.1.99`) y los hostnames que se listen en la variable `PIPO_DEV_ORIGINS` del `.env` (separados por coma, por ejemplo el de Tailscale Funnel).

En Windows usar `mvnw.cmd` en lugar de `./mvnw`.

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

Toda la API exige estar logueado, salvo `POST /api/auth/login`, `/api/auth/logout` y los de la cuenta por mail (`registro`, `verificar-mail`, `olvide-clave`, `olvide-usuario`, `restablecer-clave`). El login devuelve un JWT (HS256) en una cookie `pipo_token` con `HttpOnly` y `SameSite=Strict`: el JavaScript del front no la ve. Se vence a las 8 horas (`pipo.jwt.expiration`).

| Endpoint | Descripción |
|----------|-------------|
| `POST /api/auth/login` | Recibe `{username, password}`, responde `{username, rol}` y crea la cookie. Tras 5 fallos seguidos de un usuario, bloquea ese usuario 15 minutos (429) |
| `POST /api/auth/registro` | Pública. Recibe `{username, email, password}` (usuario de 3 a 50 caracteres con letras, números, `.`, `-` o `_`; mail con formato válido; contraseña de 8 a 72) y crea una cuenta **sin verificar** con rol USUARIO (201). Manda el mail de confirmación; si no se puede mandar, no queda nada guardado (503). Responde 409 si el usuario o el mail ya existen y 429 si hay demasiadas solicitudes o se pidió otro mail hace menos de 30 segundos |
| `POST /api/auth/verificar-mail` | Pública. Recibe `{token}` (el código del link del mail, que dura 24 horas) y pasa la cuenta a **pendiente**: recién ahí le aparece la solicitud al administrador |
| `POST /api/auth/olvide-clave` | Pública. Recibe `{email}` y, si hay una cuenta confirmada con ese mail, manda un link (dura 1 hora, un solo uso) para elegir otra contraseña. Responde siempre 202 |
| `POST /api/auth/olvide-usuario` | Pública. Recibe `{email}` y manda el nombre de usuario. Responde siempre 202 |
| `POST /api/auth/restablecer-clave` | Pública. Recibe `{token, password}` del link de recuperación y cambia la contraseña. Gasta el link y cualquier otro que hubiera |
| `POST /api/auth/logout` | Borra la cookie |
| `GET /api/auth/me` | Devuelve el usuario logueado, con el rol que tiene en la base ahora |

**Roles y cuentas.** Hay dos roles: `ADMIN` (ve todo y además gestiona los usuarios) y `USUARIO` (productos y stock, sin la parte de usuarios). El alta tiene tres pasos: 1) la persona se registra desde el login con usuario, mail y contraseña y queda `SIN_VERIFICAR`; 2) confirma su mail con el link que le llega y pasa a `PENDIENTE`, que es lo que ve el administrador; 3) un administrador la acepta y le da un rol, y queda `ACTIVO`. Mientras no esté activa no puede entrar: el login responde 403 con el motivo (solo si la contraseña era correcta, para no confirmar que el usuario existe). El primer ADMIN se crea con el `.env`. Se entra siempre con usuario y contraseña; el mail sirve para confirmar y recuperar la cuenta.

**Mails.** `PIPO_APP_URL` es la dirección que llevan los links y `SPRING_MAIL_HOST`/`PORT`/`USERNAME`/`PASSWORD` configuran el servidor SMTP (ver `.env.example`; con Gmail hace falta una "contraseña de aplicación"). Sin SMTP, en `dev` los mails salen por el log del backend con el link para copiar, y en otros perfiles el registro falla. Los links llevan un código al azar de un solo uso y en la base solo se guarda su hash (SHA-256). Un mismo mail recibe como máximo un mail cada 30 segundos (`PIPO_MAIL_ESPERA`, por ejemplo `60s` o `0s`), los pedidos de recuperación responden igual exista o no el mail y se envían en segundo plano (así no se averigua qué mails están registrados), y quien nunca confirmó el mail puede volver a registrarse (las cuentas sin confirmar vencidas se borran solas). Los usuarios que existían antes de pedir el mail (y el admin, si no define `PIPO_ADMIN_EMAIL`) no tienen mail y, por ahora, no pueden recuperar la cuenta por esta vía.

**Administración de usuarios** (solo ADMIN: el resto recibe 403 en todo `/api/usuarios`):

| Endpoint | Descripción |
|----------|-------------|
| `GET /api/usuarios` | Todos los usuarios, con su mail y su estado, en el orden en que se atienden: primero los `PENDIENTE` (confirmaron el mail, esperan al administrador), después los `SIN_VERIFICAR` (se les mandó el mail y no lo confirmaron; traen `venceEn`, cuándo vence su link) y al final los `ACTIVO` |
| `POST /api/usuarios/{id}/aceptar` | Acepta una solicitud y le da el rol de `{rol}` |
| `PUT /api/usuarios/{id}/rol` | Cambia el rol de un usuario activo. Nadie puede cambiarse el propio, así que siempre queda al menos un ADMIN |
| `DELETE /api/usuarios/{id}` | Elimina un usuario, rechaza una solicitud o descarta un mail sin confirmar. Nadie puede eliminarse a sí mismo |

El rol y el acceso se leen de la base en cada petición, no del token: si un administrador cambia el rol de alguien o lo elimina, vale al instante, aunque esa persona tenga una cookie de 8 horas sin vencer. En el front, la pestaña **Usuarios** (`/usuarios`) solo aparece para ADMIN y tiene tres listas: *Esperan tu aceptación* (para aceptar con un rol o rechazar), *Mails enviados sin confirmar* (con el mail y cuánto falta para que venza el link, y la opción de descartarlos) y *Usuarios validados* (para cambiar el rol o eliminar). El panel avisa cuántas solicitudes esperan. **Cuánto duran los links:** el de confirmar el mail, 24 horas; el de cambiar la contraseña, 1 hora; los dos se pueden usar una sola vez. Cuando vence el de confirmación, la cuenta sin confirmar se borra sola la próxima vez que alguien se registra, y esa persona puede volver a pedirla con el mismo usuario.

Variables de entorno:

| Variable | Uso |
|----------|-----|
| `PIPO_JWT_SECRET` | Clave de firma, mínimo 32 caracteres. Obligatoria fuera de `dev`; en `dev` se genera una al azar y las sesiones se pierden al reiniciar |
| `PIPO_ADMIN_USER` / `PIPO_ADMIN_PASSWORD` | Primer usuario `ADMIN` (8 a 72 caracteres), se crea solo si no hay usuarios. En `dev`, si no se define la contraseña, se genera una y se muestra una vez en el log (`Usuario inicial creado`) |
| `PIPO_ADMIN_EMAIL` | Mail del primer `ADMIN` (opcional), para que pueda recuperar la contraseña |
| `PIPO_APP_URL` | Dirección del front que llevan los links de los mails (por defecto `http://localhost:3000`) |
| `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD`, `PIPO_MAIL_FROM` | Servidor SMTP y remitente de los mails (ver `.env.example`) |
| `PIPO_CORS_ORIGINS` | Orígenes permitidos por CORS |

En `prod` la cookie es `Secure` (solo viaja por HTTPS). En el perfil `test` la seguridad está abierta para no romper los tests existentes; quien escriba tests de seguridad debe quitar esa cadena (`SecurityConfig.filtrosAbiertos`).

En el front, `src/proxy.ts` manda a `/login` si no hay cookie (chequeo optimista: el backend es quien valida el token) y `src/services/api.ts` vuelve al login ante cualquier 401.

## Control de versiones

- `.gitignore` excluye `target/`, `data/` y `*.db`, `HELP.md`, `.mvn/wrapper/maven-wrapper.jar` y archivos de IDEs (IntelliJ, Eclipse/STS, NetBeans, VS Code).
- `.gitattributes` normaliza los finales de línea de los scripts del wrapper.
- Rama principal: `main`.

## API de productos

| Método | Ruta              | Descripción                                    |
|--------|-------------------|------------------------------------------------|
| GET    | `/api/productos`  | Lista todos los productos                      |
| POST   | `/api/productos`  | Crea un producto. Devuelve `201` con el producto creado |

Cuerpo del `POST`: `{"nombre": "Fugazzeta", "precio": 9500.50, "tipo": "PIZZA"}`. Validaciones: nombre obligatorio (máx. 100), precio mayor a cero con hasta 2 decimales, tipo `PIZZA` o `EMPANADA`. Si hay errores responde `400` con un mensaje por campo: `{"nombre": "El nombre es obligatorio"}`.

## Tabla `producto`

Entidad `Producto` (se crea sola por Hibernate en `data/database.db`):

| Columna  | Tipo            | Notas                                   |
|----------|-----------------|-----------------------------------------|
| `id`     | integer (PK)    | Autogenerado                            |
| `nombre` | varchar(255)    |                                         |
| `precio` | numeric(38,2)   | `BigDecimal` en Java                    |
| `tipo`   | varchar(255)    | `PIZZA` o `EMPANADA` (check constraint) |

Para verla sin consola: en IntelliJ, pestaña *Database* > `+` > *Data Source* > *SQLite* y elegir `data/database.db`; o con DB Browser for SQLite.

## Precios y SQLite

SQLite no tiene tipo decimal: la columna `precio` (`numeric`) guarda los valores con decimales como `real` (número de coma flotante binario). Comprobado: con las validaciones actuales (hasta 10 enteros y 2 decimales) los precios se guardan y se leen de vuelta sin cambios, pero **las operaciones hechas dentro de SQL** acumulan error, por ejemplo `sum(0.1 + 0.2)` da `0.30000000000000004` y no es igual a `0.3`. Mientras los totales se calculen en Java con `BigDecimal` no hay problema. Si se necesitan sumas o comparaciones exactas en SQL, hay que guardar el precio en centavos (entero) o migrar a PostgreSQL (`numeric` real).

## Pendiente / notas

- Los metadatos del `pom.xml` (`name`, `description`, `url`, `licenses`, `developers`, `scm`) están vacíos y conviene completarlos.
- Edición y baja de productos (hoy hay `GET` y `POST /api/productos`); `DatosIniciales` es provisorio y se puede quitar ahora que existe el alta.
- Definir las pantallas del front (hoy solo la lista de productos).
- Generar los tipos de TypeScript del front automáticamente desde el backend (`springdoc-openapi` + `openapi-typescript`), en lugar de mantener `frontend/src/types/` a mano.
