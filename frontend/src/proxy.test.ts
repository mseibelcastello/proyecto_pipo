// @vitest-environment node
import { NextRequest } from "next/server";
import { describe, expect, it } from "vitest";
import { proxy } from "./proxy";

const pedido = (ruta: string, cookie?: string) =>
  new NextRequest(`http://localhost:3000${ruta}`, cookie ? { headers: { cookie: `pipo_token=${cookie}` } } : undefined);

const csp = (respuesta: Response) => respuesta.headers.get("content-security-policy") ?? "";

describe("proxy: CSP", () => {
  it("agrega la política a las pantallas, con un nonce en los scripts", () => {
    const respuesta = proxy(pedido("/login"));

    expect(csp(respuesta)).toMatch(/script-src 'self' 'nonce-[A-Za-z0-9+/=]+' 'strict-dynamic'/);
    expect(csp(respuesta)).toContain("frame-ancestors 'none'");
  });

  it("cada pedido lleva un nonce distinto", () => {
    const nonce = (r: Response) => /'nonce-([^']+)'/.exec(csp(r))?.[1];

    expect(nonce(proxy(pedido("/login")))).not.toBe(nonce(proxy(pedido("/login"))));
  });

  it("le pasa a Next el nonce y la política en el pedido, que es de donde los toma para sus scripts", () => {
    const respuesta = proxy(pedido("/login"));
    const nonce = /'nonce-([^']+)'/.exec(csp(respuesta))?.[1];

    // NextResponse.next({ request: { headers } }) publica las cabeceras del pedido modificado así:
    expect(respuesta.headers.get("x-middleware-request-x-nonce")).toBe(nonce);
    expect(respuesta.headers.get("x-middleware-request-content-security-policy")).toBe(csp(respuesta));
  });
});

describe("proxy: sesión", () => {
  it.each(["/login", "/registro", "/verificar", "/recuperar", "/restablecer"])("%s se abre sin sesión", (ruta) => {
    const respuesta = proxy(pedido(ruta));

    expect(respuesta.status).toBe(200);
    expect(csp(respuesta)).not.toBe("");
  });

  it.each(["/", "/productos", "/stock", "/usuarios"])("%s sin cookie manda al login", (ruta) => {
    const respuesta = proxy(pedido(ruta));

    expect(respuesta.status).toBe(307);
    expect(respuesta.headers.get("location")).toBe("http://localhost:3000/login");
  });

  it("con cookie deja pasar", () => {
    expect(proxy(pedido("/productos", "abc")).status).toBe(200);
  });
});
