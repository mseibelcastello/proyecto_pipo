import "server-only";
import { cookies } from "next/headers";
import { redirect } from "next/navigation";
import { cache } from "react";
import type { Producto } from "@/types/producto";
import type { StockItem } from "@/types/stock";
import type { Usuario, UsuarioAdmin } from "@/types/usuario";

// Lecturas de la API que se hacen en el servidor de Next al armar cada pantalla, así llega el HTML ya con
// los datos. Acá no hay "mismo origen", así que se necesita la URL completa del backend, y la cookie de
// sesión del navegador hay que reenviarla a mano. Para cambiar datos se usa api.ts, desde el navegador.
const API_URL = process.env.API_URL ?? "http://localhost:8080";

async function leer<T>(ruta: string): Promise<T> {
  const respuesta = await fetch(`${API_URL}${ruta}`, {
    headers: { cookie: (await cookies()).toString() },
    cache: "no-store",
  });

  // Sin sesión o vencida: al login (en el navegador lo hace api.ts).
  if (respuesta.status === 401) {
    redirect("/login");
  }
  if (!respuesta.ok) {
    throw new Error(`El backend respondió ${respuesta.status}`);
  }

  return respuesta.json();
}

export const getProductos = () => leer<Producto[]>("/api/productos");

export const getStock = () => leer<StockItem[]>("/api/stock");

// cache(): si la cabecera y la pantalla piden el usuario en la misma carga, se consulta una sola vez.
export const getYo = cache(() => leer<Usuario>("/api/auth/me"));

// Solo para administradores: el backend responde 403 a los demás.
export const getUsuarios = () => leer<UsuarioAdmin[]>("/api/usuarios");
