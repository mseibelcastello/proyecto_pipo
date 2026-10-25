import { describe, expect, it } from "vitest";
import { puedeGestionarProductos } from "./permisos";

describe("puedeGestionarProductos", () => {
  it.each([
    ["ADMIN", true],
    ["DUENIO", true],
    ["COCINA", false],
  ] as const)("%s -> %s", (rol, esperado) => {
    expect(puedeGestionarProductos(rol)).toBe(esperado);
  });
});
