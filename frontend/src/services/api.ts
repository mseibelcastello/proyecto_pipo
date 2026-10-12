import type { NuevoProducto, Producto } from "@/types/producto";

// En el navegador se usan rutas relativas (/api/...): Next las reenvía al backend (ver next.config.ts).
// En el servidor de Next no hay "mismo origen", así que se necesita la URL completa del backend.
const API_URL =
  typeof window === "undefined" ? (process.env.API_URL ?? "http://localhost:8080") : "";

export type Ping = { status: string };

export async function getPing(): Promise<Ping> {
  const respuesta = await fetch(`${API_URL}/api/ping`);

  if (!respuesta.ok) {
    throw new Error(`El backend respondió ${respuesta.status}`);
  }

  return respuesta.json();
}

export async function getProductos(): Promise<Producto[]> {
  const respuesta = await fetch(`${API_URL}/api/productos`);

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
  const respuesta = await fetch(url, {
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
  const respuesta = await fetch(`${API_URL}/api/productos/${id}`, { method: "DELETE" });

  if (!respuesta.ok) {
    throw new Error(`El backend respondió ${respuesta.status}`);
  }
}
