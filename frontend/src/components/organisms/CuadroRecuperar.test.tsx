import { cleanup, fireEvent, render, screen, waitFor } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { ErrorValidacion, olvideElUsuario, olvideLaClave } from "@/services/api";
import CuadroRecuperar from "./CuadroRecuperar";

vi.mock("@/services/api", async (importar) => ({
  ...(await importar<typeof import("@/services/api")>()),
  olvideLaClave: vi.fn(),
  olvideElUsuario: vi.fn(),
}));

beforeEach(() => vi.clearAllMocks());
afterEach(cleanup);

const escribirMail = (mail: string) =>
  fireEvent.change(screen.getByLabelText("Mail"), { target: { value: mail } });

describe("CuadroRecuperar", () => {
  it("'Cambiar mi contraseña' pide el link con ese mail", async () => {
    vi.mocked(olvideLaClave).mockResolvedValue();
    render(<CuadroRecuperar />);

    escribirMail("ana@ejemplo.com");
    fireEvent.click(screen.getByRole("button", { name: "Cambiar mi contraseña" }));

    await waitFor(() => expect(olvideLaClave).toHaveBeenCalledWith("ana@ejemplo.com"));
    expect(olvideElUsuario).not.toHaveBeenCalled();
  });

  it("Enter en el campo del mail pide el link para cambiar la contraseña", async () => {
    vi.mocked(olvideLaClave).mockResolvedValue();
    render(<CuadroRecuperar />);

    escribirMail("ana@ejemplo.com");
    fireEvent.submit(screen.getByLabelText("Mail"));

    await waitFor(() => expect(olvideLaClave).toHaveBeenCalledWith("ana@ejemplo.com"));
    expect(olvideElUsuario).not.toHaveBeenCalled();
  });

  it("'Recordarme mi usuario' pide el recordatorio", async () => {
    vi.mocked(olvideElUsuario).mockResolvedValue();
    render(<CuadroRecuperar />);

    escribirMail("ana@ejemplo.com");
    fireEvent.click(screen.getByRole("button", { name: "Recordarme mi usuario" }));

    await waitFor(() => expect(olvideElUsuario).toHaveBeenCalledWith("ana@ejemplo.com"));
  });

  it("la respuesta no revela si había una cuenta con ese mail", async () => {
    vi.mocked(olvideLaClave).mockResolvedValue();
    render(<CuadroRecuperar />);

    escribirMail("nadie@ejemplo.com");
    fireEvent.click(screen.getByRole("button", { name: "Cambiar mi contraseña" }));

    expect(await screen.findByText(/Si hay una cuenta con ese mail, te mandamos un mail/)).toBeTruthy();
  });

  it("un mail con formato inválido se marca en el campo", async () => {
    vi.mocked(olvideLaClave).mockRejectedValue(new ErrorValidacion({ email: "El mail no es válido" }));
    render(<CuadroRecuperar />);

    escribirMail("roto");
    fireEvent.click(screen.getByRole("button", { name: "Cambiar mi contraseña" }));

    expect(await screen.findByText("El mail no es válido")).toBeTruthy();
  });
});
