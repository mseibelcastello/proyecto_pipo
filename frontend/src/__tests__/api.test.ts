import { beforeEach, describe, expect, it, vi } from "vitest";
import {
  actualizarProducto,
  crearProducto,
  eliminarProducto,
  ErrorValidacion,
  getPing,
  getProductos,
} from "@/services/api";

const datos = { nombre: "Fugazzeta", precio: 9500, tipo: "PIZZA" as const };

function respuesta(status: number, cuerpo?: unknown) {
  return {
    ok: status >= 200 && status < 300,
    status,
    json: async () => {
      if (cuerpo === undefined) throw new Error("sin cuerpo");
      return cuerpo;
    },
  } as Response;
}

const fetchMock = vi.fn();

beforeEach(() => {
  fetchMock.mockReset();
  vi.stubGlobal("fetch", fetchMock);
});

describe("getPing", () => {
  it("devuelve el estado del backend", async () => {
    fetchMock.mockResolvedValue(respuesta(200, { status: "ok" }));
    expect(await getPing()).toEqual({ status: "ok" });
    expect(fetchMock).toHaveBeenCalledWith("/api/ping");
  });

  it("falla si el backend responde con error", async () => {
    fetchMock.mockResolvedValue(respuesta(500));
    await expect(getPing()).rejects.toThrow("500");
  });
});

describe("getProductos", () => {
  it("devuelve la lista", async () => {
    const lista = [{ id: 1, ...datos }];
    fetchMock.mockResolvedValue(respuesta(200, lista));
    expect(await getProductos()).toEqual(lista);
    expect(fetchMock).toHaveBeenCalledWith("/api/productos");
  });

  it("falla si el backend responde con error", async () => {
    fetchMock.mockResolvedValue(respuesta(503));
    await expect(getProductos()).rejects.toThrow("503");
  });
});

describe("crearProducto", () => {
  it("envía un POST con el producto en JSON", async () => {
    fetchMock.mockResolvedValue(respuesta(201, { id: 5, ...datos }));
    expect(await crearProducto(datos)).toEqual({ id: 5, ...datos });

    const [url, opciones] = fetchMock.mock.calls[0];
    expect(url).toBe("/api/productos");
    expect(opciones.method).toBe("POST");
    expect(opciones.headers).toEqual({ "Content-Type": "application/json" });
    expect(JSON.parse(opciones.body)).toEqual(datos);
  });

  it("convierte un 400 en ErrorValidacion con los mensajes por campo", async () => {
    fetchMock.mockResolvedValue(respuesta(400, { nombre: "El nombre es obligatorio" }));
    const error = await crearProducto(datos).catch((e) => e);
    expect(error).toBeInstanceOf(ErrorValidacion);
    expect(error.errores).toEqual({ nombre: "El nombre es obligatorio" });
  });

  it("usa un mensaje general si el 400 no tiene la forma esperada", async () => {
    fetchMock.mockResolvedValue(respuesta(400, { nombre: 123 }));
    const error = await crearProducto(datos).catch((e) => e);
    expect(error.errores).toEqual({ general: "Los datos enviados no son válidos" });
  });

  it("usa un mensaje general si el 400 no es JSON", async () => {
    fetchMock.mockResolvedValue(respuesta(400));
    const error = await crearProducto(datos).catch((e) => e);
    expect(error).toBeInstanceOf(ErrorValidacion);
    expect(error.errores.general).toBeDefined();
  });

  it("lanza un error común ante otros fallos", async () => {
    fetchMock.mockResolvedValue(respuesta(500));
    const error = await crearProducto(datos).catch((e) => e);
    expect(error).not.toBeInstanceOf(ErrorValidacion);
    expect(error.message).toContain("500");
  });
});

describe("actualizarProducto", () => {
  it("envía un PUT a la URL del producto", async () => {
    fetchMock.mockResolvedValue(respuesta(200, { id: 3, ...datos }));
    expect(await actualizarProducto(3, datos)).toEqual({ id: 3, ...datos });

    const [url, opciones] = fetchMock.mock.calls[0];
    expect(url).toBe("/api/productos/3");
    expect(opciones.method).toBe("PUT");
  });

  it("convierte un 400 en ErrorValidacion", async () => {
    fetchMock.mockResolvedValue(respuesta(400, { precio: "El precio debe ser mayor a cero" }));
    await expect(actualizarProducto(3, datos)).rejects.toBeInstanceOf(ErrorValidacion);
  });

  it("lanza un error común si el producto no existe", async () => {
    fetchMock.mockResolvedValue(respuesta(404, { general: "No existe el producto 3" }));
    await expect(actualizarProducto(3, datos)).rejects.toThrow("404");
  });
});

describe("eliminarProducto", () => {
  it("envía un DELETE", async () => {
    fetchMock.mockResolvedValue(respuesta(204));
    await expect(eliminarProducto(7)).resolves.toBeUndefined();
    expect(fetchMock).toHaveBeenCalledWith("/api/productos/7", { method: "DELETE" });
  });

  it("falla si el backend responde con error", async () => {
    fetchMock.mockResolvedValue(respuesta(404));
    await expect(eliminarProducto(7)).rejects.toThrow("404");
  });
});
