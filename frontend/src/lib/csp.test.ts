import { describe, expect, it } from "vitest";
import { construirCsp, generarNonce } from "./csp";

const directiva = (csp: string, nombre: string) =>
  csp.split("; ").find((d) => d.startsWith(`${nombre} `) || d === nombre);

describe("construirCsp en producción", () => {
  const csp = construirCsp("ABC123", false);

  it("los scripts solo corren si son del sitio o llevan el nonce, y nunca en línea sin él", () => {
    expect(directiva(csp, "script-src")).toBe("script-src 'self' 'nonce-ABC123' 'strict-dynamic'");
    expect(csp).not.toContain("'unsafe-inline'");
    expect(csp).not.toContain("'unsafe-eval'");
  });

  it("los estilos también exigen el nonce", () => {
    expect(directiva(csp, "style-src")).toBe("style-src 'self' 'nonce-ABC123'");
  });

  it("no deja salir datos a otros servidores ni cargar plugins ni meter la página en un iframe", () => {
    expect(directiva(csp, "connect-src")).toBe("connect-src 'self'");
    expect(directiva(csp, "form-action")).toBe("form-action 'self'");
    expect(directiva(csp, "object-src")).toBe("object-src 'none'");
    expect(directiva(csp, "base-uri")).toBe("base-uri 'self'");
    expect(directiva(csp, "frame-ancestors")).toBe("frame-ancestors 'none'");
    expect(directiva(csp, "default-src")).toBe("default-src 'self'");
  });

  it("no permite cargar nada de dominios externos", () => {
    expect(csp).not.toMatch(/https?:\/\//);
    expect(csp).not.toContain("*");
  });
});

describe("construirCsp en desarrollo", () => {
  const csp = construirCsp("ABC123", true);

  it("abre eval y los estilos en línea, que Next necesita para recargar y mostrar errores", () => {
    expect(directiva(csp, "script-src")).toContain("'unsafe-eval'");
    expect(directiva(csp, "style-src")).toBe("style-src 'self' 'unsafe-inline'");
  });

  it("igual sigue exigiendo el nonce en los scripts", () => {
    expect(directiva(csp, "script-src")).toContain("'nonce-ABC123'");
  });
});

describe("generarNonce", () => {
  it("es distinto en cada llamada", () => {
    const nonces = new Set(Array.from({ length: 50 }, generarNonce));
    expect(nonces.size).toBe(50);
  });

  it("solo tiene caracteres que entran en una cabecera sin escapar", () => {
    expect(generarNonce()).toMatch(/^[A-Za-z0-9+/]+=*$/);
  });
});
