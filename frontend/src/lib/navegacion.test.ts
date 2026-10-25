import { describe, expect, it } from "vitest";
import { esActiva, opcionesDeNavegacion } from "./navegacion";

describe("opcionesDeNavegacion", () => {
  it.each(["ADMIN", "DUENIO"] as const)("%s ve inicio, productos y stock", (rol) => {
    expect(opcionesDeNavegacion(rol).map((o) => o.href)).toEqual(["/", "/productos", "/stock"]);
  });

  it("COCINA no ve productos", () => {
    expect(opcionesDeNavegacion("COCINA").map((o) => o.href)).toEqual(["/", "/stock"]);
  });
});

describe("esActiva", () => {
  it("el inicio solo está activo en la raíz", () => {
    expect(esActiva("/", "/")).toBe(true);
    expect(esActiva("/", "/stock")).toBe(false);
  });

  it("una sección está activa en sus pantallas internas", () => {
    expect(esActiva("/productos", "/productos")).toBe(true);
    expect(esActiva("/productos", "/productos/editar/3")).toBe(true);
  });

  it("no confunde rutas que solo empiezan igual", () => {
    expect(esActiva("/stock", "/stock-viejo")).toBe(false);
  });
});
