import { cleanup, fireEvent, render, screen, waitFor } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { ErrorValidacion, registrar } from "@/services/api";
import CuadroRegistro from "./CuadroRegistro";

vi.mock("@/services/api", async (importar) => ({
  ...(await importar<typeof import("@/services/api")>()),
  registrar: vi.fn(),
}));

beforeEach(() => vi.clearAllMocks());
afterEach(cleanup);

function completar(usuario: string, clave: string, repetida: string, mail = "ana@ejemplo.com") {
  fireEvent.change(screen.getByLabelText("Usuario"), { target: { value: usuario } });
  fireEvent.change(screen.getByLabelText("Mail"), { target: { value: mail } });
  fireEvent.change(screen.getByLabelText("Contraseña (mínimo 8 caracteres)"), { target: { value: clave } });
  fireEvent.change(screen.getByLabelText("Repetí la contraseña"), { target: { value: repetida } });
  fireEvent.click(screen.getByRole("button", { name: "Pedir cuenta" }));
}

describe("CuadroRegistro", () => {
  it("si las contraseñas no coinciden avisa y no llama al backend", () => {
    render(<CuadroRegistro />);

    completar("ana", "clave-segura-1", "clave-segura-2");

    expect(screen.getByText("Las contraseñas no coinciden")).toBeTruthy();
    expect(registrar).not.toHaveBeenCalled();
  });

  it("al enviar bien avisa que hay que confirmar el mail y que después un administrador la acepta", async () => {
    vi.mocked(registrar).mockResolvedValue({ username: "ana", rol: "USUARIO" });
    render(<CuadroRegistro />);

    completar("ana", "clave-segura-1", "clave-segura-1");

    await waitFor(() => expect(registrar).toHaveBeenCalledWith("ana", "ana@ejemplo.com", "clave-segura-1"));
    expect(await screen.findByText(/Te mandamos un mail a/)).toBeTruthy();
    expect(screen.getByText("ana@ejemplo.com")).toBeTruthy();
    expect(screen.getByText(/que tiene que aceptarla/)).toBeTruthy();
    expect(screen.getByText("Confirmás tu mail").closest("li")?.getAttribute("aria-current")).toBe("step");
    expect(screen.getByRole("link", { name: "Ir a iniciar sesión" })).toBeTruthy();
  });

  it("muestra el error del backend debajo del campo, por ejemplo un usuario repetido", async () => {
    vi.mocked(registrar).mockRejectedValue(new ErrorValidacion({ username: "Ese nombre de usuario ya está en uso" }));
    render(<CuadroRegistro />);

    completar("ana", "clave-segura-1", "clave-segura-1");

    expect(await screen.findByText("Ese nombre de usuario ya está en uso")).toBeTruthy();
    expect(screen.queryByText(/Te mandamos un mail a/)).toBeNull();
  });

  it("muestra el error del mail debajo del campo si ya está registrado", async () => {
    vi.mocked(registrar).mockRejectedValue(new ErrorValidacion({ email: "Ese mail ya está registrado" }));
    render(<CuadroRegistro />);

    completar("ana", "clave-segura-1", "clave-segura-1");

    expect(await screen.findByText("Ese mail ya está registrado")).toBeTruthy();
  });

  it("si no hay conexión, avisa con un mensaje general", async () => {
    vi.mocked(registrar).mockRejectedValue(new TypeError("fetch failed"));
    render(<CuadroRegistro />);

    completar("ana", "clave-segura-1", "clave-segura-1");

    expect(await screen.findByText(/¿Está corriendo el backend\?/)).toBeTruthy();
  });
});
