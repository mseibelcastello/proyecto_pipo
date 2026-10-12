import type { NuevoProducto, Producto } from "@/types/producto";

// URL base del backend Spring. Se puede cambiar con la variable de entorno NEXT_PUBLIC_API_URL (el prefijo NEXT_PUBLIC_ la hace visible también en el navegador).
const API_URL = process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8080";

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

export async function crearProducto(datos: NuevoProducto): Promise<Producto> {
  const respuesta = await fetch(`${API_URL}/api/productos`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(datos),
  });

  if (respuesta.status === 400) {
    throw new ErrorValidacion(await respuesta.json());
  }
  if (!respuesta.ok) {
    throw new Error(`El backend respondió ${respuesta.status}`);
  }

  return respuesta.json();
}
