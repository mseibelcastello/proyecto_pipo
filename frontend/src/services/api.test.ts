import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import {
  aceptarUsuario,
  actualizarProducto,
  cambiarRolUsuario,
  crearProducto,
  eliminarUsuario,
  ErrorLogin,
  ErrorNoAutenticado,
  ErrorValidacion,
  guardarStock,
  login,
  olvideElUsuario,
  olvideLaClave,
  registrar,
  restablecerClave,
  verificarMail,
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

describe("login de una cuenta pendiente", () => {
  it("un 403 trae el aviso de que falta la aprobación", async () => {
    fetchFalso.mockResolvedValueOnce(
      responder(403, { general: "Tu cuenta todavía no fue aceptada por un administrador" }),
    );

    const error = await login("ana", "clave-segura-1").catch((e) => e);

    expect(error).toBeInstanceOf(ErrorLogin);
    expect(error.message).toBe("Tu cuenta todavía no fue aceptada por un administrador");
  });
});

describe("registrar", () => {
  it("envía usuario y contraseña a /api/auth/registro sin pedir sesión", async () => {
    fetchFalso.mockResolvedValueOnce(responder(201, { username: "ana", rol: "USUARIO" }));

    await expect(registrar("ana", "ana@ejemplo.com", "clave-segura-1")).resolves.toEqual({ username: "ana", rol: "USUARIO" });

    const [url, init] = fetchFalso.mock.calls[0];
    expect(url).toBe("/api/auth/registro");
    expect(init.method).toBe("POST");
    expect(JSON.parse(init.body)).toEqual({ username: "ana", email: "ana@ejemplo.com", password: "clave-segura-1" });
  });

  it.each([400, 409, 429, 503])("un %s trae el motivo por campo", async (estado) => {
    fetchFalso.mockResolvedValueOnce(responder(estado, { username: "Ese nombre de usuario ya está en uso" }));

    const error = await registrar("ana", "ana@ejemplo.com", "clave-segura-1").catch((e) => e);

    expect(error).toBeInstanceOf(ErrorValidacion);
    expect(error.errores.username).toBe("Ese nombre de usuario ya está en uso");
  });

  it("un 401 no vuelve al login: sin sesión es lo normal", async () => {
    fetchFalso.mockResolvedValueOnce(responder(401));

    await expect(registrar("ana", "ana@ejemplo.com", "clave-segura-1")).rejects.toThrow("El backend respondió 401");
    expect(irA).not.toHaveBeenCalled();
  });
});

describe("administración de usuarios", () => {
  it("acepta una solicitud con el rol elegido", async () => {
    fetchFalso.mockResolvedValueOnce(responder(200, { id: 3, username: "nuevo", rol: "ADMIN", estado: "ACTIVO" }));

    await aceptarUsuario(3, "ADMIN");

    const [url, init] = fetchFalso.mock.calls[0];
    expect(url).toBe("/api/usuarios/3/aceptar");
    expect(init.method).toBe("POST");
    expect(JSON.parse(init.body)).toEqual({ rol: "ADMIN" });
  });

  it("cambia el rol con PUT", async () => {
    fetchFalso.mockResolvedValueOnce(responder(200, { id: 2, username: "beto", rol: "ADMIN", estado: "ACTIVO" }));

    await cambiarRolUsuario(2, "ADMIN");

    expect(fetchFalso.mock.calls[0][0]).toBe("/api/usuarios/2/rol");
    expect(fetchFalso.mock.calls[0][1].method).toBe("PUT");
  });

  it("elimina con DELETE", async () => {
    fetchFalso.mockResolvedValueOnce(responder(204));

    await expect(eliminarUsuario(2)).resolves.toBeUndefined();

    expect(fetchFalso.mock.calls[0][0]).toBe("/api/usuarios/2");
    expect(fetchFalso.mock.calls[0][1].method).toBe("DELETE");
  });

  it("un 409 trae el motivo, por ejemplo al eliminarse a uno mismo", async () => {
    fetchFalso.mockResolvedValueOnce(responder(409, { general: "No podés eliminar tu propio usuario" }));

    const error = await eliminarUsuario(1).catch((e) => e);

    expect(error).toBeInstanceOf(ErrorValidacion);
    expect(error.errores.general).toBe("No podés eliminar tu propio usuario");
  });
});

describe("cuenta por mail", () => {
  it("confirma el mail con el código del link, sin pedir sesión", async () => {
    fetchFalso.mockResolvedValueOnce(responder(204));

    await expect(verificarMail("abc")).resolves.toBeUndefined();

    const [url, init] = fetchFalso.mock.calls[0];
    expect(url).toBe("/api/auth/verificar-mail");
    expect(init.method).toBe("POST");
    expect(JSON.parse(init.body)).toEqual({ token: "abc" });
  });

  it("un link vencido trae el motivo", async () => {
    fetchFalso.mockResolvedValueOnce(responder(400, { general: "El link no es válido o ya venció. Pedí uno nuevo" }));

    const error = await verificarMail("viejo").catch((e) => e);

    expect(error).toBeInstanceOf(ErrorValidacion);
    expect(error.errores.general).toBe("El link no es válido o ya venció. Pedí uno nuevo");
    expect(irA).not.toHaveBeenCalled();
  });

  it.each([
    ["olvideLaClave", olvideLaClave, "/api/auth/olvide-clave"],
    ["olvideElUsuario", olvideElUsuario, "/api/auth/olvide-usuario"],
  ])("%s manda el mail y acepta la respuesta 202 sin cuerpo", async (_nombre, funcion, ruta) => {
    fetchFalso.mockResolvedValueOnce(responder(202));

    await expect(funcion("ana@ejemplo.com")).resolves.toBeUndefined();

    expect(fetchFalso.mock.calls[0][0]).toBe(ruta);
    expect(JSON.parse(fetchFalso.mock.calls[0][1].body)).toEqual({ email: "ana@ejemplo.com" });
  });

  it("un mail con formato inválido trae el error del campo", async () => {
    fetchFalso.mockResolvedValueOnce(responder(400, { email: "El mail no es válido" }));

    const error = await olvideLaClave("roto").catch((e) => e);

    expect(error.errores.email).toBe("El mail no es válido");
  });

  it("restablece la contraseña con el código y la contraseña nueva", async () => {
    fetchFalso.mockResolvedValueOnce(responder(204));

    await restablecerClave("abc", "clave-nueva-123");

    expect(fetchFalso.mock.calls[0][0]).toBe("/api/auth/restablecer-clave");
    expect(JSON.parse(fetchFalso.mock.calls[0][1].body)).toEqual({ token: "abc", password: "clave-nueva-123" });
  });
});
