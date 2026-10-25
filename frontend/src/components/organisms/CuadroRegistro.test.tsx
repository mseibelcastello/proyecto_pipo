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

function completar(usuario: string, clave: string, repetida: string) {
  fireEvent.change(screen.getByLabelText("Usuario"), { target: { value: usuario } });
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

  it("al enviar bien explica que falta que un administrador la acepte", async () => {
    vi.mocked(registrar).mockResolvedValue({ username: "ana", rol: "USUARIO" });
    render(<CuadroRegistro />);

    completar("ana", "clave-segura-1", "clave-segura-1");

    await waitFor(() => expect(registrar).toHaveBeenCalledWith("ana", "clave-segura-1"));
    expect(await screen.findByText(/Un administrador tiene que aceptarla/)).toBeTruthy();
    expect(screen.getByRole("link", { name: "Ir a iniciar sesión" })).toBeTruthy();
  });

  it("muestra el error del backend debajo del campo, por ejemplo un usuario repetido", async () => {
    vi.mocked(registrar).mockRejectedValue(new ErrorValidacion({ username: "Ese nombre de usuario ya está en uso" }));
    render(<CuadroRegistro />);

    completar("ana", "clave-segura-1", "clave-segura-1");

    expect(await screen.findByText("Ese nombre de usuario ya está en uso")).toBeTruthy();
    expect(screen.queryByText(/Un administrador tiene que aceptarla/)).toBeNull();
  });

  it("si no hay conexión, avisa con un mensaje general", async () => {
    vi.mocked(registrar).mockRejectedValue(new TypeError("fetch failed"));
    render(<CuadroRegistro />);

    completar("ana", "clave-segura-1", "clave-segura-1");

    expect(await screen.findByText(/¿Está corriendo el backend\?/)).toBeTruthy();
  });
});
