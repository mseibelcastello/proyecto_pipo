import { describe, expect, it } from "vitest";
import { formatearFecha, formatearPrecio } from "./formato";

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
