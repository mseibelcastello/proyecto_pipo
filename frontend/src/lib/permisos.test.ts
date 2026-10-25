import { describe, expect, it } from "vitest";
import { puedeGestionarUsuarios } from "./permisos";

describe("puedeGestionarUsuarios", () => {
  it.each([
    ["ADMIN", true],
    ["USUARIO", false],
  ] as const)("%s -> %s", (rol, esperado) => {
    expect(puedeGestionarUsuarios(rol)).toBe(esperado);
  });
});
