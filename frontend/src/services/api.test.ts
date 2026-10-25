import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import {
  actualizarProducto,
  crearProducto,
  ErrorLogin,
  ErrorNoAutenticado,
  ErrorValidacion,
  guardarStock,
  login,
} from "./api";

const fetchFalso = vi.fn();
const irA = vi.fn();

function responder(estado: number, cuerpo?: unknown) {
  return new Response(cuerpo === undefined ? null : JSON.stringify(cuerpo), { status: estado });
}

beforeEach(() => {
  vi.stubGlobal("fetch", fetchFalso);
  vi.stubGlobal("location", { assign: irA });
});

afterEach(() => {
  vi.unstubAllGlobals();
  vi.clearAllMocks();
});

describe("productos", () => {
  const datos = { nombre: "Muzzarella", precio: 9000, tipo: "PIZZA" } as const;

  it("crea con POST y devuelve el producto", async () => {
    fetchFalso.mockResolvedValueOnce(responder(201, { id: 1, ...datos }));

    await expect(crearProducto(datos)).resolves.toEqual({ id: 1, ...datos });

    const [url, init] = fetchFalso.mock.calls[0];
    expect(url).toBe("/api/productos");
    expect(init.method).toBe("POST");
    expect(JSON.parse(init.body)).toEqual(datos);
  });

  it("actualiza con PUT a /api/productos/{id}", async () => {
    fetchFalso.mockResolvedValueOnce(responder(200, { id: 7, ...datos }));

    await actualizarProducto(7, datos);

    expect(fetchFalso.mock.calls[0][0]).toBe("/api/productos/7");
    expect(fetchFalso.mock.calls[0][1].method).toBe("PUT");
  });

  it("un 400 trae el mensaje de cada campo", async () => {
    fetchFalso.mockResolvedValueOnce(responder(400, { nombre: "El nombre es obligatorio" }));

    const error = await crearProducto(datos).catch((e) => e);

    expect(error).toBeInstanceOf(ErrorValidacion);
    expect(error.errores).toEqual({ nombre: "El nombre es obligatorio" });
  });

  it("un 400 que no es {campo: mensaje} da un mensaje general", async () => {
    fetchFalso.mockResolvedValueOnce(responder(400, { raro: 5 }));

    const error = await crearProducto(datos).catch((e) => e);

    expect(error.errores).toEqual({ general: "Los datos enviados no son válidos" });
  });

  it("otro error del backend es un error común", async () => {
    fetchFalso.mockResolvedValueOnce(responder(500));

    await expect(crearProducto(datos)).rejects.toThrow("El backend respondió 500");
  });
});

describe("sesión vencida", () => {
  it("un 401 cierra la sesión y vuelve al login", async () => {
    fetchFalso.mockResolvedValue(responder(401));

    await expect(crearProducto({ nombre: "x", precio: 1, tipo: "PIZZA" })).rejects.toBeInstanceOf(
      ErrorNoAutenticado,
    );

    expect(fetchFalso).toHaveBeenCalledWith("/api/auth/logout", { method: "POST" });
    expect(irA).toHaveBeenCalledWith("/login");
  });
});

describe("stock", () => {
  it("un 404 trae el motivo del backend", async () => {
    fetchFalso.mockResolvedValueOnce(responder(404, { general: "No existe el producto 3" }));

    const error = await guardarStock([{ productoId: 3, cantidad: 5 }]).catch((e) => e);

    expect(error).toBeInstanceOf(ErrorValidacion);
    expect(error.errores.general).toBe("No existe el producto 3");
  });
});

describe("login", () => {
  it("devuelve el usuario si las credenciales son correctas", async () => {
    fetchFalso.mockResolvedValueOnce(responder(200, { username: "admin", rol: "ADMIN" }));

    await expect(login("admin", "clave")).resolves.toEqual({ username: "admin", rol: "ADMIN" });
  });

  it("un 401 es 'credenciales incorrectas', no una sesión vencida", async () => {
    fetchFalso.mockResolvedValueOnce(responder(401, { general: "Usuario o contraseña incorrectos" }));

    const error = await login("admin", "mal").catch((e) => e);

    expect(error).toBeInstanceOf(ErrorLogin);
    expect(error.message).toBe("Usuario o contraseña incorrectos");
    expect(irA).not.toHaveBeenCalled();
  });

  it("si falla de otra forma, da un mensaje genérico", async () => {
    fetchFalso.mockResolvedValueOnce(responder(500));

    await expect(login("a", "b")).rejects.toThrow("No se pudo iniciar sesión. Probá de nuevo.");
  });
});
