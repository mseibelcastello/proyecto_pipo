import { describe, expect, it } from "vitest";
import { describirVencimiento, formatearFecha, formatearPrecio } from "./formato";

describe("formatearPrecio", () => {
  it("usa pesos argentinos sin decimales", () => {
    expect(formatearPrecio(9000)).toMatch(/^\$\s?9\.000$/);
  });
});

describe("formatearFecha", () => {
  it("muestra el mismo día que mandó el backend, sin correrse por la zona horaria", () => {
    expect(formatearFecha("2026-10-24")).toBe("sábado, 24 de octubre de 2026");
    expect(formatearFecha("2026-01-01")).toBe("jueves, 1 de enero de 2026");
  });
});

describe("describirVencimiento", () => {
  const AHORA = 1_000_000_000_000;
  const min = (n: number) => n * 60_000;
  const hora = (n: number) => n * 3_600_000;

  it.each([
    [hora(23) + min(30), "Vence en 23 h"],
    [hora(1), "Vence en 1 h"],
    [min(59), "Vence en 59 min"],
    [min(1), "Vence en 1 min"],
    [1000, "Vence en 1 min"],
  ])("faltando %i ms dice %j", (falta, esperado) => {
    expect(describirVencimiento(AHORA + falta, AHORA)).toEqual({ texto: esperado, vencido: false });
  });

  it.each([
    [10_000, "Venció hace un momento"],
    [min(5), "Venció hace 5 min"],
    [hora(3) + min(20), "Venció hace 3 h"],
    [hora(24), "Venció hace 1 día"],
    [hora(72), "Venció hace 3 días"],
  ])("pasados %i ms dice %j", (paso, esperado) => {
    expect(describirVencimiento(AHORA - paso, AHORA)).toEqual({ texto: esperado, vencido: true });
  });
});
