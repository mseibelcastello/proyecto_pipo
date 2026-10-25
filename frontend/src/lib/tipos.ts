import type { TipoProducto } from "@/types/producto";
import type { Rol } from "@/types/usuario";

// Cómo se muestra cada tipo de producto.
export const TIPOS: Record<TipoProducto, { etiqueta: string }> = {
  PIZZA: { etiqueta: "Pizza" },
  EMPANADA: { etiqueta: "Empanada" },
};

export const OPCIONES_TIPO = (Object.keys(TIPOS) as TipoProducto[]).map((tipo) => ({
  valor: tipo,
  etiqueta: TIPOS[tipo].etiqueta,
}));

// Cómo se muestra cada rol de usuario.
export const ROLES: Record<Rol, { etiqueta: string }> = {
  ADMIN: { etiqueta: "Administrador" },
  USUARIO: { etiqueta: "Usuario" },
};

export const OPCIONES_ROL = (Object.keys(ROLES) as Rol[]).map((rol) => ({
  valor: rol,
  etiqueta: ROLES[rol].etiqueta,
}));
