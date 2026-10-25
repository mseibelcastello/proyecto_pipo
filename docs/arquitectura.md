# Arquitectura

Son dos aplicaciones separadas: un backend en Spring Boot que expone una API REST sobre SQLite, y un front en Next.js que la consume. El navegador solo habla con el front.

```mermaid
flowchart LR
    N[Navegador] -->|"páginas y /api/..."| F[Next.js :3000]
    F -->|"reenvía /api/..."| B[Spring Boot :8080]
    B --> D[(SQLite)]
    B -->|SMTP| M[Servidor de mail]
```

El front reenvía `/api/...` al backend con un *rewrite* de `next.config.ts`. Por eso el navegador ve un solo origen, la cookie de sesión es del mismo sitio y no hace falta CORS. Las pantallas, además, pueden pedirle datos al backend desde el servidor de Next antes de armar el HTML.

## Backend

Código en `src/main/java/com/proyecto/pipo/`. Está en capas, y una capa solo le habla a la de abajo.

| Paquete | Qué hay |
|---------|---------|
| `controller` | Los endpoints (`/api/**`). Reciben el pedido, validan y delegan. `ManejadorErrores` traduce cada excepción a un JSON y un código HTTP |
| `service` | La lógica de negocio. Ver abajo |
| `repository` | Acceso a la base con Spring Data JPA |
| `model` | Las entidades (`Producto`, `StockDiario`, `Usuario`, `TokenUsuario`) y sus enums |
| `dto` | Lo que entra y sale de la API. Las validaciones están en los `*Request` |
| `exception` | Errores de negocio. Cada uno tiene su código HTTP en `ManejadorErrores` |
| `security` | `SecurityConfig` (qué rutas son públicas y cuáles exigen rol), `JwtService` y `CookieDeSesion` |
| `mail` | Envío de mails: `Correo` y sus variantes, `NotificadorCuenta` (arma los textos) y `SegundoPlano` (cola de envío) |
| `config` | CORS y los datos iniciales (productos de ejemplo en dev, primer administrador) |

**Servicios.** Los de productos y stock (`ProductoService`, `StockService`) son directos. Los de cuentas se reparten así:

- `RegistroService`: alta de cuentas y limpieza de las que no confirmaron el mail.
- `CuentaService`: confirmar el mail y recuperar usuario o contraseña.
- `UsuarioAdminService`: lo que hace un administrador (listar, aceptar, cambiar rol, eliminar).
- `AuthService`: login y cierre de sesiones. Usa `LimitadorDeLogin` para los intentos fallidos.
- `TokenUsuarioService`: genera y consume los links de un solo uso.
- `LimiteEnvios`: evita mandar dos mails seguidos al mismo destinatario.

La base se explica en [base-de-datos.md](base-de-datos.md) y los endpoints en [api.md](api.md).

## Front

Código en `frontend/src/`. Next.js con App Router, React 19 y TypeScript. No usa librerías de UI: los estilos son CSS Modules propios y los íconos son SVG.

**Atomic Design.** Los componentes están en cuatro niveles dentro de `components/`, y uno solo usa componentes de su nivel o de uno inferior:

- `atoms`: piezas mínimas (botón, campo, chip).
- `molecules`: combinan átomos (campo con etiqueta, tarjeta de stock, confirmación de borrado).
- `organisms`: secciones completas (cabecera, formulario de producto, tablero de stock).
- `templates`: la estructura de una pantalla, con sesión o sin ella.

Las páginas (`app/`) juntan una plantilla con sus organismos. Cada componente tiene su CSS en `styles/`, en las mismas carpetas.

**Otras carpetas.**

| Carpeta | Qué hay |
|---------|---------|
| `services` | `servidor.ts` para leer datos desde el servidor de Next y `api.ts` para los cambios (guardar, eliminar, cerrar sesión) desde el navegador |
| `hooks` | `useStock`, las cantidades que se editan en pantalla |
| `lib` | Funciones sin interfaz: formato de precios y fechas, permisos por rol, menú, reglas del stock, CSP |
| `types` | Los tipos de la API. Se mantienen a mano |
| `proxy.ts` | Antes de cada pedido: manda al login si no hay cookie y pone la CSP |

**Cómo se cargan los datos.** Las pantallas son componentes de servidor: Next le pide los datos al backend (reenviando la cookie) y el HTML llega ya armado. Mientras tanto se ve una barra de carga. Si el backend no responde, `app/error.tsx` muestra un aviso con un botón para reintentar.

**Responsive.** Se diseña primero para el celular y se amplía en 480, 768 y 1024 px. Desde 768 px el menú de hamburguesa se reemplaza por enlaces en la cabecera.

### Pantallas

| Ruta | Para qué |
|------|----------|
| `/login`, `/registro` | Entrar y pedir una cuenta |
| `/verificar` | Confirma el mail (se toca un botón; no se confirma al abrir el link porque algunos programas de mail abren los links solos y gastarían el código) |
| `/recuperar`, `/restablecer` | Recuperar el usuario o cambiar la contraseña |
| `/` | Panel con cifras, últimos productos y accesos |
| `/productos` | Lista de productos. Al tocar uno se abre un panel lateral para editarlo o eliminarlo; «Agregar producto» abre el mismo panel vacío |
| `/stock` | Una tarjeta por producto con lo que queda hoy. Al tocarla se abre el panel para cargar la cantidad, con atajos (pizzas +1, +5, +10; empanadas +6, +12, +24) |
| `/usuarios` | Solo administradores: solicitudes por aceptar, mails sin confirmar y usuarios activos |

El panel lateral (`PanelLateral`) es un `<dialog>` nativo que comparten Productos y Stock. Se cierra con la X, con Escape o tocando el fondo.

## Cuentas y roles

Hay dos roles. `ADMIN` ve todo y además administra usuarios; `USUARIO` ve productos y stock. El front esconde la pestaña de usuarios a quien no es admin, pero la barrera real es el backend, que responde `403`.

El alta tiene tres pasos:

1. La persona se registra desde el login con usuario, mail y contraseña. Queda `SIN_VERIFICAR`.
2. Toca el link que le llega por mail. Pasa a `PENDIENTE`.
3. Un administrador la acepta y le da un rol. Pasa a `ACTIVO` y recién ahí puede entrar.

El primer administrador se crea al arrancar por primera vez, con `PIPO_ADMIN_USER` y `PIPO_ADMIN_PASSWORD` del `.env`.

El rol y el estado se leen de la base en cada pedido, no del token. Si un administrador cambia el rol de alguien o lo elimina, vale al instante.

### Sesión

El login devuelve un JWT firmado (HS256) en la cookie `pipo_token`. Es `HttpOnly` (el JavaScript de la página no la ve), `SameSite=Strict` y, en producción, `Secure`. Dura 8 horas.

Aunque el JWT no se guarda en el servidor, se puede invalidar: cada usuario tiene un número (`version_sesion`) que viaja dentro del token y se compara con la base en cada pedido. Si no coinciden, `401`. Ese número sube cuando la persona cierra sesión, cambia la contraseña o le cambian el rol, y con eso se cierran todas sus sesiones abiertas, en todos los dispositivos.

### Intentos de login

Se cuentan los fallos por usuario en una ventana móvil. Por defecto, 5 en 15 minutos. Pasado el límite, el login responde `429` con `Retry-After`, incluso con la contraseña correcta. Un usuario inexistente también cuenta, para no revelar cuáles existen. Los contadores viven en memoria y se reinician con el backend.

Tiene un costo: quien sepa un nombre de usuario puede dejarlo 15 minutos sin poder entrar. Es lo que pasa con cualquier bloqueo por cuenta.

También hay un límite por IP, pero viene apagado. Detrás de Next el backend no ve la IP real de forma confiable (Next no la agrega a `X-Forwarded-For` y deja pasar la que mande el cliente), así que activarlo sin un proxy que la ponga bien bloquearía a todos juntos o se podría esquivar. Se prende con `PIPO_LOGIN_LIMITE_POR_IP=true`.

### Mails

Se usan para confirmar la cuenta y para recuperarla. Salen por SMTP desde el servidor configurado en `SPRING_MAIL_*`; en desarrollo, sin SMTP, el contenido sale por el log del backend con el link para copiar.

- Los links llevan un código al azar de un solo uso. En la base queda solo su hash.
- El de confirmar el mail dura 24 horas y el de cambiar la contraseña, 1 hora.
- Los mails se mandan en segundo plano, por una cola de hasta 100. Si el SMTP está lento o caído, el pedido no se cuelga.
- A un mismo destinatario se le manda como máximo un mail cada 30 segundos.
- Los pedidos de recuperación responden siempre `202`, exista o no el mail, para no revelar qué cuentas hay.
- Quien nunca confirmó puede volver a registrarse con el mismo usuario. Las cuentas sin confirmar cuyo link venció se borran la próxima vez que alguien se registra.

Para que no caigan en spam conviene usar una dirección con `https` en `PIPO_APP_URL` (los dominios `*.ts.net`, los links `http` y `localhost` tienen mala reputación), pedirle a los destinatarios que marquen el primer mail como «No es spam» y revisar en Gmail («Mostrar original») que SPF y DKIM digan PASS.

## Seguridad del front

Cada pantalla sale con una Content-Security-Policy que arma `lib/csp.ts` y pone `proxy.ts`:

- Los scripts y estilos solo corren si traen el *nonce* de ese pedido, un código al azar que Next le agrega a lo suyo. Un `<script>` inyectado en la página no se ejecuta.
- `connect-src`, `form-action`, `img-src` y `font-src` quedan limitados al propio sitio: un script no podría mandar datos afuera.
- No se permiten plugins, ni un `<base>` ajeno, ni meter la app en un iframe.
- En desarrollo se habilita `unsafe-eval` y los estilos en línea, que Next necesita para recargar. En producción no.

Esto tiene consecuencias para quien programe el front:

- Todas las páginas se arman en cada pedido (hay un `await connection()` en el layout). Por eso no se usa `cacheComponents` ni el prerenderizado parcial: no son compatibles con el nonce.
- No se pueden usar estilos en línea (`style={{...}}`) ni `dangerouslySetInnerHTML`. La barra de stock usa `<progress>` por eso.
- Una política más simple (`script-src 'self'`) rompe la app, porque cada página trae scripts en línea con los datos de React.

Si una pantalla nueva se ve rota o no responde, lo primero es mirar la consola del navegador por bloqueos de CSP.

`next.config.ts` agrega además HSTS, `X-Content-Type-Options`, `X-Frame-Options`, `Referrer-Policy` y `Permissions-Policy`. Las respuestas de la API llevan su propia CSP restrictiva (`default-src 'none'`).

## Límites conocidos

- No hay pantalla de pedidos. El backend sabe descontar stock (`StockService.descontar`, atómico y sin bajar de cero), pero ningún endpoint lo usa todavía, así que las barras de stock solo se mueven al cargar.
- Los usuarios anteriores al mail, y el administrador si no define `PIPO_ADMIN_EMAIL`, no tienen mail y no pueden recuperar su cuenta. Tampoco hay pantalla para cambiar la contraseña estando logueado.
- Cerrar sesión cierra todos los dispositivos de la persona, no solo el actual.
- Rechazar una solicitud es lo mismo que eliminarla: no queda registro.
- Fuera de `dev`, si no hay SMTP el registro responde `201` igual y la cuenta se descarta (se avisa en el log).
- Los tipos del front se mantienen a mano. Se podrían generar desde el backend con `springdoc-openapi` y `openapi-typescript`.
