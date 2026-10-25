# API

Todo cuelga de `/api` y habla JSON. El front nunca la llama directo: el navegador pide `/api/...` a Next, que reenvía al backend (puerto 8080 en desarrollo).

## Cómo funciona

**Sesión.** `POST /api/auth/login` deja una cookie `pipo_token` (`HttpOnly`, `SameSite=Strict`) con un JWT que dura 8 horas. Después alcanza con mandar esa cookie. Todas las rutas la exigen, salvo las que dicen *pública*. Sin cookie válida la respuesta es `401`.

**Errores.** Siempre vienen como JSON.

- Si falla la validación de un campo: `400` con `{ "campo": "mensaje" }`.
  ```json
  { "nombre": "El nombre es obligatorio" }
  ```
- Cualquier otro error: `{ "general": "mensaje" }` con el estado que corresponda.
  ```json
  { "general": "No existe el producto 42" }
  ```
- Un par de errores del alta de usuarios vienen con la clave del campo (`username` o `email`) para que el front los muestre debajo del input.

**Códigos que se repiten**

| Código | Cuándo |
|--------|--------|
| `400` | Validación, JSON mal formado o link de mail inválido |
| `401` | No hay sesión, venció, o se cerró (logout, cambio de clave o de rol) |
| `403` | Cuenta sin aceptar o mail sin confirmar (en el login), o rol insuficiente (en `/api/usuarios`) |
| `404` | El producto o el usuario no existe |
| `409` | El pedido choca con el estado actual (usuario o mail repetido, operación no permitida) |
| `429` | Demasiados intentos o demasiados mails seguidos |
| `503` | No se pudo encolar el mail |

---

## Productos

Para cualquier usuario con sesión.

### `GET /api/productos`

Lista todos los productos.

```json
[
  { "id": 1, "nombre": "Muzzarella", "precio": 9000.00, "tipo": "PIZZA" },
  { "id": 3, "nombre": "Empanada de carne", "precio": 1800.00, "tipo": "EMPANADA" }
]
```

### `POST /api/productos`

Crea un producto. Responde `201` con el producto creado.

```json
{ "nombre": "Fugazzeta", "precio": 9500.50, "tipo": "PIZZA" }
```

| Campo | Regla |
|-------|-------|
| `nombre` | Obligatorio, hasta 100 caracteres |
| `precio` | Obligatorio, mayor a cero, hasta 2 decimales |
| `tipo` | `PIZZA` o `EMPANADA` |

### `PUT /api/productos/{id}`

Modifica un producto. Mismo cuerpo que el alta. Responde `200` con el producto, o `404` si no existe.

### `DELETE /api/productos/{id}`

Lo elimina junto con todo su stock cargado. Responde `204`, o `404` si no existe.

---

## Stock

El stock es siempre el de hoy. La fecha la pone el servidor, el cliente no la manda.

### `GET /api/stock`

Devuelve **todos** los productos, con su stock de hoy. Si todavía no se cargó, las cantidades son 0.

```json
[
  {
    "productoId": 1,
    "nombre": "Muzzarella",
    "tipo": "PIZZA",
    "fecha": "2026-10-25",
    "cantidadInicial": 20,
    "cantidadDisponible": 14
  }
]
```

`cantidadInicial` es lo que se cargó a la mañana y `cantidadDisponible` lo que queda después de las ventas.

### `PUT /api/stock`

Fija la cantidad cargada hoy de los productos que se manden. Los demás no se tocan, así que se puede mandar uno solo.

```json
{ "items": [ { "productoId": 1, "cantidad": 20 } ] }
```

Lo que ya se vendió se conserva: `cantidadDisponible = cantidad - vendido`. Devuelve la lista completa como `GET /api/stock`.

| Código | Cuándo |
|--------|--------|
| `400` | `cantidad` menor a 0 o mayor a 10000, o menor a lo ya vendido hoy |
| `404` | Algún `productoId` no existe |

### `POST /api/stock/copiar-ayer`

Copia a hoy las cantidades del último día que tenga stock cargado. Sin cuerpo. Devuelve la lista como `GET /api/stock`, o `404` si no hay ningún día anterior.

---

## Cuenta

Bajo `/api/auth`. El alta de una cuenta tiene tres pasos: registrarse, confirmar el mail y esperar que un administrador la acepte (más detalle en [arquitectura](arquitectura.md#cuentas-y-roles)).

### `POST /api/auth/login`

Pública. Responde con el usuario y deja la cookie de sesión.

```json
// pedido
{ "username": "ana", "password": "clave-segura-1" }
// respuesta 200
{ "username": "ana", "rol": "USUARIO" }
```

| Código | Cuándo |
|--------|--------|
| `401` | Usuario o contraseña incorrectos |
| `403` | La contraseña es correcta pero la cuenta no puede entrar: no confirmó el mail, o todavía no la aceptó un administrador. El mensaje dice cuál de las dos |
| `429` | Demasiados fallos contra esa cuenta (5 en 15 minutos por defecto). Viene con la cabecera `Retry-After` en segundos, y vale aunque la contraseña sea correcta |

El `403` solo se muestra si la contraseña era correcta, para que nadie pueda averiguar qué usuarios existen.

### `POST /api/auth/registro`

Pública. Crea una cuenta con rol `USUARIO` en estado `SIN_VERIFICAR` y manda el mail de confirmación. Responde `201`.

```json
{ "username": "ana", "email": "ana@ejemplo.com", "password": "clave-segura-1" }
```

| Campo | Regla |
|-------|-------|
| `username` | 3 a 50 caracteres: letras, números, `.`, `-` y `_` |
| `email` | Formato `algo@dominio.ext`, hasta 254 caracteres |
| `password` | 8 a 72 caracteres |

| Código | Cuándo |
|--------|--------|
| `409` | El usuario (clave `username`) o el mail (clave `email`) ya existen. Quien nunca confirmó el mail puede volver a registrarse con el mismo usuario |
| `429` | Hay demasiadas solicitudes sin atender (50 pendientes o 200 sin confirmar), o se pidió otro mail hace menos de 30 segundos |
| `503` | La cola de envío de mails está llena. No queda nada guardado |

El mail sale en segundo plano. Si el SMTP está caído, el registro igual responde `201` y la cuenta se descarta sin avisar; en la práctica la persona no recibe el mail y vuelve a intentar.

### `POST /api/auth/verificar-mail`

Pública. Recibe el código del link del mail. La cuenta pasa a `PENDIENTE`. Responde `204`.

```json
{ "token": "No8DKRp4zD0s..." }
```

`400` si el link no es válido, ya se usó o venció (24 horas).

### `POST /api/auth/olvide-clave`

Pública. Manda un link para elegir otra contraseña, si existe una cuenta confirmada con ese mail.

```json
{ "email": "ana@ejemplo.com" }
```

Responde `202` **exista o no** el mail, para que no se pueda averiguar qué mails están registrados.

### `POST /api/auth/olvide-usuario`

Pública. Igual que la anterior, pero el mail trae el nombre de usuario. Responde siempre `202`.

### `POST /api/auth/restablecer-clave`

Pública. Cambia la contraseña con el código del link (vale 1 hora). Responde `204` y cierra todas las sesiones abiertas de esa cuenta.

```json
{ "token": "uUv2VyA...", "password": "otra-clave-456" }
```

### `POST /api/auth/logout`

Pública, a propósito: tiene que funcionar aunque el token esté vencido. Responde `204` y borra la cookie. Si el token era válido, además cierra las sesiones de esa cuenta en todos los dispositivos.

### `GET /api/auth/me`

Devuelve quién está logueado, con el rol que tiene **ahora** en la base.

```json
{ "username": "ana", "rol": "USUARIO" }
```

---

## Usuarios (solo ADMIN)

Todo `/api/usuarios` responde `403` a quien no es administrador.

### `GET /api/usuarios`

Todos los usuarios, en el orden en que hay que atenderlos: primero los `PENDIENTE`, después los `SIN_VERIFICAR` y al final los `ACTIVO`.

```json
[
  { "id": 4, "username": "beto", "email": "beto@ejemplo.com", "rol": "USUARIO",
    "estado": "PENDIENTE", "venceEn": null },
  { "id": 5, "username": "carla", "email": "carla@ejemplo.com", "rol": "USUARIO",
    "estado": "SIN_VERIFICAR", "venceEn": 1793000000000 }
]
```

`venceEn` solo viene en los `SIN_VERIFICAR`: cuándo vence su link, en milisegundos desde 1970. El `email` puede ser `null` en usuarios anteriores a que se pidiera el mail.

### `POST /api/usuarios/{id}/aceptar`

Acepta una solicitud y le da un rol. Pasa a `ACTIVO`.

```json
{ "rol": "USUARIO" }
```

`409` si la persona no confirmó el mail o ya estaba aceptada. `404` si no existe.

### `PUT /api/usuarios/{id}/rol`

Cambia el rol de un usuario activo. Mismo cuerpo que la anterior. Esa persona queda sin sesión y tiene que volver a entrar. `409` si querés cambiarte el rol a vos mismo, para que siempre quede al menos un administrador.

### `DELETE /api/usuarios/{id}`

Elimina un usuario, rechaza una solicitud o descarta un mail sin confirmar. Responde `204`. `409` si te querés eliminar a vos mismo.

---

## Otros

### `GET /api/ping`

Responde `{ "status": "ok" }`. Sirve para saber si el backend está vivo, pero pide sesión como todo lo demás, así que sin cookie da `401` (que igual prueba que está arriba).
