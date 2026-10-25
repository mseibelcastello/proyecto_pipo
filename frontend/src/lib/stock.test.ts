import { describe, expect, it } from "vitest";
import type { StockItem } from "@/types/stock";
import { aCantidad, estadoDe, MAXIMO_STOCK, totalDe, vendidoDe } from "./stock";

const item = (inicial: number, disponible: number, tipo: StockItem["tipo"] = "PIZZA"): StockItem => ({
  productoId: 1,
  nombre: "x",
  tipo,
  fecha: "2026-10-24",
  cantidadInicial: inicial,
  cantidadDisponible: disponible,
});

describe("estadoDe", () => {
  it.each([
    [0, 0, "sinCargar"],
    [20, 0, "agotado"],
    [20, 4, "poco"],
    [20, 5, "bien"],
    [20, 20, "bien"],
  ] as const)("cargado %i, quedan %i -> %s", (inicial, disponible, esperado) => {
    expect(estadoDe(item(inicial, disponible))).toBe(esperado);
  });
});

describe("vendidoDe", () => {
  it("es lo cargado menos lo que queda", () => {
    expect(vendidoDe(item(20, 14))).toBe(6);
  });
});

describe("totalDe", () => {
  it("suma solo los productos del tipo pedido", () => {
    const items = [item(20, 14), item(10, 10), item(100, 60, "EMPANADA")];

    expect(totalDe(items, "PIZZA")).toEqual({ quedan: 24, cargado: 30 });
    expect(totalDe(items, "EMPANADA")).toEqual({ quedan: 60, cargado: 100 });
  });

  it("sin productos del tipo da cero", () => {
    expect(totalDe([], "PIZZA")).toEqual({ quedan: 0, cargado: 0 });
  });
});

describe("aCantidad", () => {
  it.each([
    ["24", 24],
    ["", 0],
    ["abc", 0],
    ["1a2b", 12],
    ["-5", 5],
    ["007", 7],
    ["99999", MAXIMO_STOCK],
  ])("%j -> %i", (texto, esperado) => {
    expect(aCantidad(texto)).toBe(esperado);
  });
});
