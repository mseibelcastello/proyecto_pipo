import { describe, expect, it } from "vitest";
import { esActiva, opcionesDeNavegacion } from "./navegacion";

describe("opcionesDeNavegacion", () => {
  it("el administrador ve todo, incluida la pestaña de usuarios", () => {
    expect(opcionesDeNavegacion("ADMIN").map((o) => o.href)).toEqual(["/", "/productos", "/stock", "/usuarios"]);
  });

  it("el usuario normal ve todo menos usuarios", () => {
    expect(opcionesDeNavegacion("USUARIO").map((o) => o.href)).toEqual(["/", "/productos", "/stock"]);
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
