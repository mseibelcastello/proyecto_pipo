# Base de datos

Es un archivo SQLite: `data/database.db`, que se crea solo la primera vez que arranca el backend y no se sube a git. Para mirarlo: `sqlite3 data/database.db` o DB Browser for SQLite.

## Diagrama entidad-relación

```mermaid
erDiagram
    PRODUCTO ||--o{ STOCK_DIARIO : "tiene stock por día"
    USUARIO  ||--o{ TOKEN_USUARIO : "recibe links por mail"

    PRODUCTO {
        INTEGER id PK
        VARCHAR nombre "hasta 100"
        NUMERIC precio "12,2"
        VARCHAR tipo "PIZZA | EMPANADA"
    }

    STOCK_DIARIO {
        INTEGER id PK
        BIGINT producto_id FK
        DATE fecha
        INTEGER cantidad_inicial
        INTEGER cantidad_disponible
    }

    USUARIO {
        INTEGER id PK
        VARCHAR username UK "hasta 50"
        VARCHAR email UK "puede ser null"
        VARCHAR password_hash "BCrypt"
        VARCHAR rol "ADMIN | USUARIO"
        VARCHAR estado "SIN_VERIFICAR | PENDIENTE | ACTIVO"
        INTEGER version_sesion "empieza en 0"
    }

    TOKEN_USUARIO {
        INTEGER id PK
        BIGINT usuario_id FK
        VARCHAR tipo "VERIFICACION | RECUPERACION"
        VARCHAR hash UK "SHA-256 del código"
        BIGINT vence_en "ms desde 1970"
    }
```

GitHub dibuja el diagrama solo. En otro editor se puede pegar el bloque en [mermaid.live](https://mermaid.live).

Los dos grupos de tablas no se relacionan entre sí: productos y stock por un lado, usuarios y sus links por el otro.

## Las tablas

### `producto`

Lo que se vende: pizzas y empanadas, con su precio. Un producto no tiene stock propio, eso está en `stock_diario`.

### `stock_diario`

Cuántas unidades de un producto hay para vender en un día. Hay **una fila por producto y por día** (`UNIQUE (producto_id, fecha)`).

- `cantidad_inicial` es lo que se cargó a la mañana.
- `cantidad_disponible` es lo que queda. Hoy solo cambia al cargar el stock; va a bajar con cada pedido cuando exista esa pantalla.
- Lo vendido no se guarda: es `cantidad_inicial - cantidad_disponible`.

Un producto sin fila para hoy se muestra con stock 0. No hace falta crear filas vacías.

### `usuario`

Las cuentas de la app.

- **`rol`**: `ADMIN` (ve todo y gestiona usuarios) o `USUARIO` (productos y stock).
- **`estado`**: en qué paso del alta está.

  | Estado | Qué pasó | ¿Puede entrar? |
  |--------|----------|----------------|
  | `SIN_VERIFICAR` | Se registró, falta que toque el link del mail | No |
  | `PENDIENTE` | Confirmó el mail, espera que un administrador la acepte | No |
  | `ACTIVO` | Aceptada | Sí |

- **`email`**: es único, pero admite varios `NULL` porque los usuarios anteriores a que se pidiera el mail no lo tienen.
- **`password_hash`**: el hash BCrypt. La contraseña en sí no se guarda en ningún lado.
- **`version_sesion`**: el token de sesión lleva este número y el backend lo compara en cada pedido. Subirlo deja sin sesión a la persona en todos los dispositivos. Se sube al cerrar sesión, cambiar la contraseña o cambiar el rol.

### `token_usuario`

Los links de un solo uso que se mandan por mail: confirmar el mail (`VERIFICACION`, 24 horas) y cambiar la contraseña (`RECUPERACION`, 1 hora). De cada link se guarda solo el hash del código, nunca el código, así que con la base a la vista no se puede armar un link válido. Pedir un link nuevo borra el anterior del mismo tipo.

## Cosas a tener en cuenta

**Borrado en cascada.** Las claves foráneas no tienen `ON DELETE CASCADE`: borrar un producto borra su stock porque lo hace el código (`ProductoService.eliminar`), no la base. Lo mismo con los tokens de un usuario. Si se borra una fila a mano con SQL, hay que borrar antes las que dependen de ella.

**Límites de largo y decimales.** SQLite hace cumplir los `NOT NULL` y los `CHECK`, pero ignora el largo del `VARCHAR` y los decimales de `NUMERIC`. Esos límites los controla la validación de la API (ver [api.md](api.md)).

**Precios.** SQLite no tiene tipo decimal y guarda `precio` como número de coma flotante. Con hasta 2 decimales se guarda y se lee sin cambios, pero si se hacen cuentas dentro de SQL (por ejemplo un `SUM`) se acumula error: `0.1 + 0.2` da `0.30000000000000004`. Mientras los totales se calculen en Java con `BigDecimal` no pasa nada. Si hace falta sumar en SQL, hay que guardar el precio en centavos o pasar a PostgreSQL.

**Concurrencia.** SQLite escribe de a una operación por vez. Para esta app alcanza. Si el proyecto crece, el paso natural es PostgreSQL, que se cambia desde la configuración.

## Migraciones

El esquema no lo crea Hibernate (`ddl-auto=none`): lo definen archivos SQL numerados en `src/main/resources/db/migration/`, y los aplica Flyway.

| Versión | Qué hace |
|---------|----------|
| `V1__esquema_inicial` | Crea `producto`, `usuario` y `stock_diario` |
| `V2__usuarios_con_estado_y_dos_roles` | Agrega `estado` a los usuarios y deja dos roles: `ADMIN` y `USUARIO` |
| `V3__email_y_tokens_de_usuario` | Agrega `email` y el estado `SIN_VERIFICAR`; crea `token_usuario` |
| `V4__version_de_sesion` | Agrega `usuario.version_sesion` |

### Cómo se aplican

Solas. Cada vez que arranca el backend, Flyway mira la tabla `flyway_schema_history` de esa base y ejecuta, en orden, las migraciones que falten. No hay ningún comando que correr. Una base nueva se arma completa.

### Cómo cambiar la base

1. Crear un archivo nuevo en `db/migration/` con el número siguiente: `V5__producto_agregar_descripcion.sql` (dos guiones bajos después del número).
2. Escribir el SQL, por ejemplo `ALTER TABLE producto ADD COLUMN descripcion VARCHAR(200);`.
3. Actualizar la entidad Java para que coincida.
4. Arrancar la app: la migración se aplica a la base local.
5. Commitear el `.sql` y la entidad juntos.

SQLite casi no deja modificar tablas con `ALTER TABLE`. Para cambiar un `CHECK` o el tipo de una columna hay que crear la tabla nueva, copiar los datos y renombrarla. V2 y V3 son ejemplos.

### Reglas

- **No editar nunca una migración que ya se aplicó.** Flyway guarda un checksum de cada archivo y, si cambió, la app no arranca. Para corregir algo se crea la siguiente.
- Si dos ramas crean el mismo número, al mezclarlas hay que renumerar una.
- Si una migración falla, la app no arranca y el log dice cuál.
- Antes de desplegar migraciones en producción, hacer un respaldo (`./prod.sh backup`).
- Para probar una migración con datos reales, copiar la base de producción con `sqlite3 data/database.db ".backup copia.db"` (no con `cp` en caliente) y usar la copia en local. Nunca al revés.
- Los datos de ejemplo no van en migraciones: `DatosIniciales` los carga por código y solo en `dev`.
- `ddl-auto` está en `none` y no en `validate` porque Hibernate valida mal contra SQLite: pide `BIGINT` donde `AUTOINCREMENT` solo admite `INTEGER`.
