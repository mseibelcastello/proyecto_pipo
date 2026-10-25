import type { NuevoProducto, Producto } from "@/types/producto";
import type { CantidadStock, StockItem } from "@/types/stock";
import type { Rol, Usuario, UsuarioAdmin } from "@/types/usuario";

// Llamadas a la API desde el navegador (alta, modificación, baja, stock, sesión). Usan rutas relativas
// (/api/...): Next las reenvía al backend (ver next.config.ts). Las lecturas de las pantallas se hacen en
// el servidor de Next (ver servidor.ts).

// El backend responde 401 cuando no hay sesión o la cookie venció.
export class ErrorNoAutenticado extends Error {
  constructor() {
    super("No autenticado");
  }
}

// Todas las llamadas pasan por acá. El token va en una cookie HttpOnly que el navegador manda solo
// (el JavaScript no la ve ni la guarda). Si el backend dice 401, la sesión no sirve: se borra la cookie
// y se vuelve al login.
async function fetchApi(url: string, init?: RequestInit): Promise<Response> {
  const respuesta = await fetch(url, init);

  if (respuesta.status === 401) {
    await fetch("/api/auth/logout", { method: "POST" }).catch(() => undefined);
    // Recarga completa a propósito: así no queda nada de la sesión anterior en la caché del router.
    // eslint-disable-next-line @next/next/no-location-assign-relative-destination
    window.location.assign("/login");
    throw new ErrorNoAutenticado();
  }

  return respuesta;
}

// Devuelve el JSON de una respuesta correcta; cualquier otro estado es un error.
async function comoJson<T>(respuesta: Response): Promise<T> {
  if (!respuesta.ok) {
    throw new Error(`El backend respondió ${respuesta.status}`);
  }
  return respuesta.json();
}

// Error 400 del backend: un mensaje por cada campo inválido, por ejemplo { nombre: "..." }.
export class ErrorValidacion extends Error {
  errores: Record<string, string>;

  constructor(errores: Record<string, string>) {
    super("Datos inválidos");
    this.errores = errores;
  }
}

// El backend responde 400 con {campo: mensaje}. Si el cuerpo no tiene esa forma, se usa un mensaje general.
async function leerErrores(respuesta: Response): Promise<Record<string, string>> {
  try {
    const cuerpo = await respuesta.json();
    if (cuerpo && typeof cuerpo === "object" && Object.values(cuerpo).every((v) => typeof v === "string")) {
      return cuerpo;
    }
  } catch {
    // El cuerpo no era JSON.
  }
  return { general: "Los datos enviados no son válidos" };
}

// Envía un JSON a la API. Un 400 (y los estados extra que se indiquen) se traduce en ErrorValidacion.
async function enviarJson<T>(
  url: string,
  method: "POST" | "PUT",
  cuerpo: unknown,
  estadosConMotivo: number[] = [400],
): Promise<T> {
  const respuesta = await fetchApi(url, {
    method,
    headers: { "Content-Type": "application/json" },
    body: cuerpo === undefined ? undefined : JSON.stringify(cuerpo),
  });

  if (estadosConMotivo.includes(respuesta.status)) {
    throw new ErrorValidacion(await leerErrores(respuesta));
  }
  return comoJson<T>(respuesta);
}

export function crearProducto(datos: NuevoProducto): Promise<Producto> {
  return enviarJson("/api/productos", "POST", datos);
}

export function actualizarProducto(id: number, datos: NuevoProducto): Promise<Producto> {
  return enviarJson(`/api/productos/${id}`, "PUT", datos);
}

export async function eliminarProducto(id: number): Promise<void> {
  const respuesta = await fetchApi(`/api/productos/${id}`, { method: "DELETE" });

  if (!respuesta.ok) {
    throw new Error(`El backend respondió ${respuesta.status}`);
  }
}

// Con el stock, un 400 o 404 trae el motivo del backend ({general: "..."}).
const ESTADOS_STOCK_CON_MOTIVO = [400, 404];

export function guardarStock(items: CantidadStock[]): Promise<StockItem[]> {
  return enviarJson("/api/stock", "PUT", { items }, ESTADOS_STOCK_CON_MOTIVO);
}

export function copiarStockDeAyer(): Promise<StockItem[]> {
  return enviarJson("/api/stock/copiar-ayer", "POST", undefined, ESTADOS_STOCK_CON_MOTIVO);
}

// Error del login (usuario o contraseña incorrectos, demasiados intentos): el mensaje viene del backend.
export class ErrorLogin extends Error {}

export async function login(username: string, password: string): Promise<Usuario> {
  // No usa fetchApi: acá un 401 significa "credenciales incorrectas", no "sesión vencida".
  const respuesta = await fetch("/api/auth/login", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ username, password }),
  });

  if (respuesta.ok) {
    return respuesta.json();
  }

  const errores = [400, 401, 403, 429].includes(respuesta.status) ? await leerErrores(respuesta) : {};
  // En un 400 el mensaje es el de un campo (por ejemplo "El usuario es obligatorio").
  const mensaje = errores.general ?? Object.values(errores)[0] ?? "No se pudo iniciar sesión. Probá de nuevo.";
  throw new ErrorLogin(mensaje);
}

// Pide una cuenta nueva. No inicia sesión: queda pendiente hasta que un administrador la acepta.
// Un 400 (datos inválidos), 409 (el nombre ya existe) o 429 (demasiadas solicitudes) trae el motivo.
export async function registrar(username: string, password: string): Promise<Usuario> {
  const respuesta = await fetch("/api/auth/registro", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ username, password }),
  });

  if (respuesta.ok) {
    return respuesta.json();
  }
  if ([400, 409, 429].includes(respuesta.status)) {
    throw new ErrorValidacion(await leerErrores(respuesta));
  }
  throw new Error(`El backend respondió ${respuesta.status}`);
}

// Administración de usuarios (solo ADMIN). Un 400, 404 o 409 trae el motivo, por ejemplo "No podés eliminar tu propio usuario".
const ESTADOS_USUARIOS_CON_MOTIVO = [400, 404, 409];

export function aceptarUsuario(id: number, rol: Rol): Promise<UsuarioAdmin> {
  return enviarJson(`/api/usuarios/${id}/aceptar`, "POST", { rol }, ESTADOS_USUARIOS_CON_MOTIVO);
}

export function cambiarRolUsuario(id: number, rol: Rol): Promise<UsuarioAdmin> {
  return enviarJson(`/api/usuarios/${id}/rol`, "PUT", { rol }, ESTADOS_USUARIOS_CON_MOTIVO);
}

// Elimina un usuario o rechaza una solicitud pendiente.
export async function eliminarUsuario(id: number): Promise<void> {
  const respuesta = await fetchApi(`/api/usuarios/${id}`, { method: "DELETE" });

  if (ESTADOS_USUARIOS_CON_MOTIVO.includes(respuesta.status)) {
    throw new ErrorValidacion(await leerErrores(respuesta));
  }
  if (!respuesta.ok) {
    throw new Error(`El backend respondió ${respuesta.status}`);
  }
}

export async function logout(): Promise<void> {
  await fetch("/api/auth/logout", { method: "POST" });
}
