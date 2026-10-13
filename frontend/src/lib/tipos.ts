import type { TipoProducto } from "@/types/producto";

// Cómo se muestra cada tipo de producto: texto e ícono de Material Icons.
export const TIPOS: Record<TipoProducto, { etiqueta: string; icono: string }> = {
  PIZZA: { etiqueta: "Pizza", icono: "local_pizza" },
  EMPANADA: { etiqueta: "Empanada", icono: "bakery_dining" },
};

export const OPCIONES_TIPO = (Object.keys(TIPOS) as TipoProducto[]).map((tipo) => ({
  valor: tipo,
  etiqueta: TIPOS[tipo].etiqueta,
}));
