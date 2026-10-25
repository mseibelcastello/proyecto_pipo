import { describe, expect, it } from "vitest";
import type { Producto } from "@/types/producto";
import { resumirProductos } from "./resumen";

const producto = (id: number, tipo: Producto["tipo"], precio: number): Producto => ({
  id,
  nombre: `Producto ${id}`,
  tipo,
  precio,
});

describe("resumirProductos", () => {
  it("sin productos no hay promedio", () => {
    expect(resumirProductos([])).toEqual({
      total: 0,
      pizzas: 0,
      empanadas: 0,
      precioPromedio: null,
      ultimos: [],
    });
  });

  it("cuenta por tipo y promedia el precio", () => {
    const resumen = resumirProductos([
      producto(1, "PIZZA", 9000),
      producto(2, "EMPANADA", 1800),
      producto(3, "EMPANADA", 2200),
    ]);

    expect(resumen.total).toBe(3);
    expect(resumen.pizzas).toBe(1);
    expect(resumen.empanadas).toBe(2);
    expect(resumen.precioPromedio).toBe(13000 / 3);
  });

  it("deja los 5 más recientes primero y no modifica la lista original", () => {
    const lista = [1, 2, 3, 4, 5, 6, 7].map((id) => producto(id, "PIZZA", 100));

    const resumen = resumirProductos(lista);

    expect(resumen.ultimos.map((p) => p.id)).toEqual([7, 6, 5, 4, 3]);
    expect(lista.map((p) => p.id)).toEqual([1, 2, 3, 4, 5, 6, 7]);
  });
});
