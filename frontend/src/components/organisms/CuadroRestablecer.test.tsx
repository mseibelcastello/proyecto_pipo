import { cleanup, fireEvent, render, screen, waitFor } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { ErrorValidacion, restablecerClave } from "@/services/api";
import CuadroRestablecer from "./CuadroRestablecer";

vi.mock("@/services/api", async (importar) => ({
  ...(await importar<typeof import("@/services/api")>()),
  restablecerClave: vi.fn(),
}));

beforeEach(() => vi.clearAllMocks());
afterEach(cleanup);

function completar(clave: string, repetida: string) {
  fireEvent.change(screen.getByLabelText("Contraseña nueva"), { target: { value: clave } });
  fireEvent.change(screen.getByLabelText("Repetí la contraseña"), { target: { value: repetida } });
  fireEvent.click(screen.getByRole("button", { name: "Cambiar contraseña" }));
}

describe("CuadroRestablecer", () => {
  it("si las contraseñas no coinciden avisa y no llama al backend", () => {
    render(<CuadroRestablecer token="abc" />);

    completar("clave-nueva-123", "clave-nueva-124");

    expect(screen.getByText("Las contraseñas no coinciden")).toBeTruthy();
    expect(restablecerClave).not.toHaveBeenCalled();
  });

  it("manda el código del link junto con la contraseña nueva", async () => {
    vi.mocked(restablecerClave).mockResolvedValue();
    render(<CuadroRestablecer token="abc" />);

    completar("clave-nueva-123", "clave-nueva-123");

    await waitFor(() => expect(restablecerClave).toHaveBeenCalledWith("abc", "clave-nueva-123"));
    expect(await screen.findByText(/tu contraseña cambió/)).toBeTruthy();
  });

  it("con un link vencido muestra el motivo y ofrece pedir otro", async () => {
    vi.mocked(restablecerClave).mockRejectedValue(
      new ErrorValidacion({ general: "El link no es válido o ya venció. Pedí uno nuevo" }),
    );
    render(<CuadroRestablecer token="viejo" />);

    completar("clave-nueva-123", "clave-nueva-123");

    expect(await screen.findByText("El link no es válido o ya venció. Pedí uno nuevo")).toBeTruthy();
    expect(screen.getByRole("link", { name: "Pedir un link nuevo" })).toBeTruthy();
  });

  it("una contraseña corta se marca en el campo con el motivo del backend", async () => {
    vi.mocked(restablecerClave).mockRejectedValue(
      new ErrorValidacion({ password: "La contraseña debe tener entre 8 y 72 caracteres" }),
    );
    render(<CuadroRestablecer token="abc" />);

    completar("corta", "corta");

    expect(await screen.findByText("La contraseña debe tener entre 8 y 72 caracteres")).toBeTruthy();
  });
});
