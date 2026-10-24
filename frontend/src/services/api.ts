import type { NuevoProducto, Producto } from "@/types/producto";
import type { CantidadStock, StockItem } from "@/types/stock";
import type { Usuario } from "@/types/usuario";

// En el navegador se usan rutas relativas (/api/...): Next las reenvía al backend (ver next.config.ts).
// En el servidor de Next no hay "mismo origen", así que se necesita la URL completa del backend.
const API_URL =
  typeof window === "undefined" ? (process.env.API_URL ?? "http://localhost:8080") : "";

// El backend responde 401 cuando no hay sesión o la cookie venció.
export class ErrorNoAutenticado extends Error {
  constructor() {
    super("No autenticado");
  }
}

// Todas las llamadas a la API pasan por acá. El token va en una cookie HttpOnly que el navegador
// manda solo (el JavaScript no la ve ni la guarda). Si el backend dice 401, la sesión no sirve:
// se borra la cookie y se vuelve al login.
async function fetchApi(url: string, init?: RequestInit): Promise<Response> {
  const respuesta = await fetch(url, init);

  if (respuesta.status === 401) {
    if (typeof window !== "undefined") {
      await fetch("/api/auth/logout", { method: "POST" }).catch(() => undefined);
      // Recarga completa a propósito: así no queda nada de la sesión anterior en la caché del router.
      // eslint-disable-next-line @next/next/no-location-assign-relative-destination
      window.location.assign("/login");
    }
    throw new ErrorNoAutenticado();
  }

  return respuesta;
}

export type Ping = { status: string };

// "cookie" solo hace falta desde el servidor de Next, que no tiene la cookie del navegador: hay que reenviarla.
export async function getPing(cookie?: string): Promise<Ping> {
  const respuesta = await fetchApi(`${API_URL}/api/ping`, cookie ? { headers: { cookie } } : undefined);

  if (!respuesta.ok) {
    throw new Error(`El backend respondió ${respuesta.status}`);
  }

  return respuesta.json();
}

export async function getProductos(): Promise<Producto[]> {
  const respuesta = await fetchApi(`${API_URL}/api/productos`);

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

// Envía un producto (alta o modificación) y traduce un 400 en ErrorValidacion.
async function enviarProducto(url: string, method: "POST" | "PUT", datos: NuevoProducto): Promise<Producto> {
  const respuesta = await fetchApi(url, {
    method,
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(datos),
  });

  if (respuesta.status === 400) {
    throw new ErrorValidacion(await leerErrores(respuesta));
  }
  if (!respuesta.ok) {
    throw new Error(`El backend respondió ${respuesta.status}`);
  }

  return respuesta.json();
}

export function crearProducto(datos: NuevoProducto): Promise<Producto> {
  return enviarProducto(`${API_URL}/api/productos`, "POST", datos);
}

export function actualizarProducto(id: number, datos: NuevoProducto): Promise<Producto> {
  return enviarProducto(`${API_URL}/api/productos/${id}`, "PUT", datos);
}

export async function eliminarProducto(id: number): Promise<void> {
  const respuesta = await fetchApi(`${API_URL}/api/productos/${id}`, { method: "DELETE" });

  if (!respuesta.ok) {
    throw new Error(`El backend respondió ${respuesta.status}`);
  }
}

// Pide o envía el stock de hoy. Un 400 o 404 trae el motivo del backend ({general: "..."}).
async function pedirStock(url: string, init?: RequestInit): Promise<StockItem[]> {
  const respuesta = await fetchApi(url, init);

  if (respuesta.status === 400 || respuesta.status === 404) {
    throw new ErrorValidacion(await leerErrores(respuesta));
  }
  if (!respuesta.ok) {
    throw new Error(`El backend respondió ${respuesta.status}`);
  }

  return respuesta.json();
}

export function getStock(): Promise<StockItem[]> {
  return pedirStock(`${API_URL}/api/stock`);
}

export function guardarStock(items: CantidadStock[]): Promise<StockItem[]> {
  return pedirStock(`${API_URL}/api/stock`, {
    method: "PUT",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ items }),
  });
}

export function copiarStockDeAyer(): Promise<StockItem[]> {
  return pedirStock(`${API_URL}/api/stock/copiar-ayer`, { method: "POST" });
}

// Error del login (usuario o contraseña incorrectos, demasiados intentos): el mensaje viene del backend.
export class ErrorLogin extends Error {}

export async function login(username: string, password: string): Promise<Usuario> {
  // No usa fetchApi: acá un 401 significa "credenciales incorrectas", no "sesión vencida".
  const respuesta = await fetch(`${API_URL}/api/auth/login`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ username, password }),
  });

  if (respuesta.ok) {
    return respuesta.json();
  }

  const errores = respuesta.status === 400 || respuesta.status === 401 || respuesta.status === 429
    ? await leerErrores(respuesta)
    : {};
  // En un 400 el mensaje es el de un campo (por ejemplo "El usuario es obligatorio").
  const mensaje = errores.general ?? Object.values(errores)[0] ?? "No se pudo iniciar sesión. Probá de nuevo.";
  throw new ErrorLogin(mensaje);
}

export async function logout(): Promise<void> {
  await fetch(`${API_URL}/api/auth/logout`, { method: "POST" });
}

// Quién está logueado: el front no puede leer la cookie, así que se lo pregunta al backend.
export async function getYo(): Promise<Usuario> {
  const respuesta = await fetchApi(`${API_URL}/api/auth/me`);

  if (!respuesta.ok) {
    throw new Error(`El backend respondió ${respuesta.status}`);
  }

  return respuesta.json();
}
