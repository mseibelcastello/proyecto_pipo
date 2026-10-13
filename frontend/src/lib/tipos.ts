import type { TipoProducto } from "@/types/producto";

// Cómo se muestra cada tipo de producto.
export const TIPOS: Record<TipoProducto, { etiqueta: string }> = {
  PIZZA: { etiqueta: "Pizza" },
  EMPANADA: { etiqueta: "Empanada" },
};

export const OPCIONES_TIPO = (Object.keys(TIPOS) as TipoProducto[]).map((tipo) => ({
  valor: tipo,
  etiqueta: TIPOS[tipo].etiqueta,
}));
