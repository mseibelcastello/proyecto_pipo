import type { TipoProducto } from "@/types/producto";
import type { StockItem } from "@/types/stock";

export type EstadoStock = "sinCargar" | "agotado" | "poco" | "bien";

// Por debajo de esta parte de lo cargado, se avisa que queda poco.
const UMBRAL_POCO = 0.2;

export const MAXIMO_STOCK = 10000; // el mismo límite que valida el backend

// Cuánto se sumó con cada atajo al cargar: las pizzas de a pocas, las empanadas por media docena, docena y dos docenas.
export const ATAJOS: Record<TipoProducto, number[]> = {
  PIZZA: [1, 5, 10],
  EMPANADA: [6, 12, 24],
};

// Lo que ya se vendió del producto hoy.
export function vendidoDe(item: StockItem): number {
  return item.cantidadInicial - item.cantidadDisponible;
}

export function estadoDe(item: StockItem): EstadoStock {
  if (item.cantidadInicial === 0) {
    return "sinCargar";
  }
  if (item.cantidadDisponible === 0) {
    return "agotado";
  }
  return item.cantidadDisponible / item.cantidadInicial <= UMBRAL_POCO ? "poco" : "bien";
}

// Cuánto queda y cuánto se cargó entre todos los productos de un tipo.
export function totalDe(items: StockItem[], tipo: TipoProducto): { quedan: number; cargado: number } {
  return items
    .filter((item) => item.tipo === tipo)
    .reduce(
      (total, item) => ({
        quedan: total.quedan + item.cantidadDisponible,
        cargado: total.cargado + item.cantidadInicial,
      }),
      { quedan: 0, cargado: 0 },
    );
}

// Lo que se escribe en el campo de cantidad, como número: solo cuentan los dígitos; vacío es 0.
export function aCantidad(texto: string): number {
  const digitos = texto.replace(/\D/g, "");
  return digitos === "" ? 0 : Math.min(Number(digitos), MAXIMO_STOCK);
}
