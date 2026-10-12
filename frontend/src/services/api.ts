import type { Producto } from "@/types/producto";

// URL base del backend Spring. Se puede cambiar con la variable de entorno API_URL.
const API_URL = process.env.API_URL ?? "http://localhost:8080";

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
