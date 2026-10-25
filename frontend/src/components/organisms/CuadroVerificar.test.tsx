import { cleanup, fireEvent, render, screen, waitFor } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { ErrorValidacion, verificarMail } from "@/services/api";
import CuadroVerificar from "./CuadroVerificar";

vi.mock("@/services/api", async (importar) => ({
  ...(await importar<typeof import("@/services/api")>()),
  verificarMail: vi.fn(),
}));

beforeEach(() => vi.clearAllMocks());
afterEach(cleanup);

describe("CuadroVerificar", () => {
  it("no confirma al abrir la página: espera a que la persona toque el botón", () => {
    render(<CuadroVerificar token="abc" />);

    expect(verificarMail).not.toHaveBeenCalled();
    expect(screen.getByRole("button", { name: "Confirmar mi mail" })).toBeTruthy();
  });

  it("al confirmar manda el código del link y avisa que la solicitud llegó al administrador", async () => {
    vi.mocked(verificarMail).mockResolvedValue();
    render(<CuadroVerificar token="abc" />);

    fireEvent.click(screen.getByRole("button", { name: "Confirmar mi mail" }));

    await waitFor(() => expect(verificarMail).toHaveBeenCalledWith("abc"));
    expect(await screen.findByText("¡Mail confirmado!")).toBeTruthy();
    expect(screen.getByText(/Tu solicitud ya está con un administrador/)).toBeTruthy();
    expect(screen.getByRole("link", { name: "Ir a iniciar sesión" })).toBeTruthy();
    expect(screen.queryByRole("button", { name: "Confirmar mi mail" })).toBeNull();
  });

  it("muestra en qué paso está: confirmar el mail, y después la espera del administrador", async () => {
    vi.mocked(verificarMail).mockResolvedValue();
    render(<CuadroVerificar token="abc" />);

    expect(screen.getByText("Confirmás tu mail").closest("li")?.getAttribute("aria-current")).toBe("step");

    fireEvent.click(screen.getByRole("button", { name: "Confirmar mi mail" }));

    await screen.findByText("¡Mail confirmado!");
    expect(screen.getByText("Un administrador te acepta").closest("li")?.getAttribute("aria-current")).toBe("step");
  });

  it("antes de tocar el botón no ofrece volver a registrarse: eso confundía", () => {
    render(<CuadroVerificar token="abc" />);

    expect(screen.queryByRole("link", { name: "Volver a registrarme" })).toBeNull();
  });

  it("un link sin código avisa que está incompleto y no deja confirmar", () => {
    render(<CuadroVerificar token="" />);

    expect(screen.getByText(/Este link está incompleto/)).toBeTruthy();
    expect(screen.queryByRole("button", { name: "Confirmar mi mail" })).toBeNull();
  });

  it("un link vencido muestra el motivo y ofrece pedir uno nuevo", async () => {
    vi.mocked(verificarMail).mockRejectedValue(new ErrorValidacion({ general: "El link no es válido o ya venció. Pedí uno nuevo" }));
    render(<CuadroVerificar token="viejo" />);

    fireEvent.click(screen.getByRole("button", { name: "Confirmar mi mail" }));

    expect(await screen.findByText("El link no es válido o ya venció. Pedí uno nuevo")).toBeTruthy();
    expect(screen.getByRole("link", { name: "Volver a registrarme" })).toBeTruthy();
  });
});
