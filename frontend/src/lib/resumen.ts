import type { Producto } from "@/types/producto";

export type Resumen = {
  total: number;
  pizzas: number;
  empanadas: number;
  precioPromedio: number | null; // null si no hay productos
  ultimos: Producto[]; // los más recientes primero
};

const CANTIDAD_ULTIMOS = 5;

// Calcula las cifras del panel a partir de la lista de productos.
export function resumirProductos(productos: Producto[]): Resumen {
  const total = productos.length;
  const suma = productos.reduce((acumulado, p) => acumulado + p.precio, 0);

  return {
    total,
    pizzas: productos.filter((p) => p.tipo === "PIZZA").length,
    empanadas: productos.filter((p) => p.tipo === "EMPANADA").length,
    precioPromedio: total > 0 ? suma / total : null,
    // Los ids crecen con cada alta, así que el id más alto es el producto más reciente.
    ultimos: [...productos].sort((a, b) => b.id - a.id).slice(0, CANTIDAD_ULTIMOS),
  };
}
