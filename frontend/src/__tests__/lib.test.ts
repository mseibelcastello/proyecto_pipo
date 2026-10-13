import { describe, expect, it } from "vitest";
import { formatearPrecio } from "@/lib/formato";
import { OPCIONES_TIPO, TIPOS } from "@/lib/tipos";

describe("formatearPrecio", () => {
  it("usa pesos argentinos sin decimales", () => {
    expect(formatearPrecio(9000)).toMatch(/\$\s?9\.000/);
    expect(formatearPrecio(1800)).toMatch(/\$\s?1\.800/);
  });

  it("redondea los decimales", () => {
    expect(formatearPrecio(9500.5)).not.toContain(",");
  });
});

describe("TIPOS", () => {
  it("define etiqueta e ícono de cada tipo", () => {
    expect(TIPOS.PIZZA).toEqual({ etiqueta: "Pizza", icono: "local_pizza" });
    expect(TIPOS.EMPANADA).toEqual({ etiqueta: "Empanada", icono: "bakery_dining" });
  });

  it("ofrece una opción por tipo para el select", () => {
    expect(OPCIONES_TIPO).toEqual([
      { valor: "PIZZA", etiqueta: "Pizza" },
      { valor: "EMPANADA", etiqueta: "Empanada" },
    ]);
  });
});
