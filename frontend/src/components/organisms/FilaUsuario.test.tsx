import { cleanup, fireEvent, render, screen, waitFor } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { aceptarUsuario, cambiarRolUsuario, eliminarUsuario, ErrorValidacion } from "@/services/api";
import type { UsuarioAdmin } from "@/types/usuario";
import FilaUsuario from "./FilaUsuario";

const refrescar = vi.fn();

vi.mock("next/navigation", () => ({ useRouter: () => ({ refresh: refrescar }) }));
vi.mock("@/services/api", async (importar) => ({
  ...(await importar<typeof import("@/services/api")>()),
  aceptarUsuario: vi.fn(),
  cambiarRolUsuario: vi.fn(),
  eliminarUsuario: vi.fn(),
}));

const pendiente: UsuarioAdmin = { id: 3, username: "nuevo", email: "nuevo@ejemplo.com", rol: "USUARIO", estado: "PENDIENTE", venceEn: null };
const activo: UsuarioAdmin = { id: 2, username: "beto", email: null, rol: "USUARIO", estado: "ACTIVO", venceEn: null };

const fila = (usuario: UsuarioAdmin, esYo = false, vence?: { texto: string; vencido: boolean }) =>
  render(<ul><FilaUsuario usuario={usuario} esYo={esYo} vence={vence} /></ul>);

beforeEach(() => vi.clearAllMocks());
afterEach(cleanup);

describe("FilaUsuario pendiente", () => {
  it("muestra el mail con el que se registró", () => {
    fila(pendiente);

    expect(screen.getByText("nuevo@ejemplo.com")).toBeTruthy();
  });

  it("acepta con el rol elegido y vuelve a pedir la lista", async () => {
    vi.mocked(aceptarUsuario).mockResolvedValue({ ...pendiente, estado: "ACTIVO", rol: "ADMIN" });
    fila(pendiente);

    fireEvent.change(screen.getByLabelText("Rol de nuevo"), { target: { value: "ADMIN" } });
    fireEvent.click(screen.getByRole("button", { name: "Aceptar" }));

    await waitFor(() => expect(aceptarUsuario).toHaveBeenCalledWith(3, "ADMIN"));
    await waitFor(() => expect(refrescar).toHaveBeenCalled());
    expect(cambiarRolUsuario).not.toHaveBeenCalled();
  });

  it("cambiar el rol de una solicitud todavía no llama al backend", () => {
    fila(pendiente);

    fireEvent.change(screen.getByLabelText("Rol de nuevo"), { target: { value: "ADMIN" } });

    expect(cambiarRolUsuario).not.toHaveBeenCalled();
  });

  it("rechazar pide confirmación antes de eliminar", async () => {
    vi.mocked(eliminarUsuario).mockResolvedValue();
    fila(pendiente);

    fireEvent.click(screen.getByRole("button", { name: "Rechazar" }));
    expect(eliminarUsuario).not.toHaveBeenCalled();

    fireEvent.click(screen.getByRole("button", { name: "Sí" }));
    await waitFor(() => expect(eliminarUsuario).toHaveBeenCalledWith(3));
  });
});

describe("FilaUsuario activo", () => {
  it("cambiar el rol lo guarda enseguida", async () => {
    vi.mocked(cambiarRolUsuario).mockResolvedValue({ ...activo, rol: "ADMIN" });
    fila(activo);

    fireEvent.change(screen.getByLabelText("Rol de beto"), { target: { value: "ADMIN" } });

    await waitFor(() => expect(cambiarRolUsuario).toHaveBeenCalledWith(2, "ADMIN"));
    await waitFor(() => expect(refrescar).toHaveBeenCalled());
  });

  it("si el backend rechaza el cambio, muestra el motivo y deja el rol que tenía", async () => {
    vi.mocked(cambiarRolUsuario).mockRejectedValue(new ErrorValidacion({ general: "Primero hay que aceptar la solicitud" }));
    fila(activo);

    fireEvent.change(screen.getByLabelText("Rol de beto"), { target: { value: "ADMIN" } });

    expect(await screen.findByText("Primero hay que aceptar la solicitud")).toBeTruthy();
    expect((screen.getByLabelText("Rol de beto") as HTMLSelectElement).value).toBe("USUARIO");
    expect(refrescar).not.toHaveBeenCalled();
  });

  it("eliminar pide confirmación y se puede cancelar", () => {
    fila(activo);

    fireEvent.click(screen.getByRole("button", { name: "Eliminar" }));
    fireEvent.click(screen.getByRole("button", { name: "No" }));

    expect(eliminarUsuario).not.toHaveBeenCalled();
    expect(screen.getByRole("button", { name: "Eliminar" })).toBeTruthy();
  });
});

describe("FilaUsuario del propio administrador", () => {
  it("no tiene controles: no puede cambiarse el rol ni eliminarse", () => {
    fila({ ...activo, username: "ana", rol: "ADMIN" }, true);

    expect(screen.getByText("Vos")).toBeTruthy();
    expect(screen.queryByRole("button")).toBeNull();
    expect(screen.queryByRole("combobox")).toBeNull();
  });
});

describe("FilaUsuario con el mail sin confirmar", () => {
  const sinConfirmar: UsuarioAdmin = {
    id: 5,
    username: "lola",
    email: "lola@ejemplo.com",
    rol: "USUARIO",
    estado: "SIN_VERIFICAR",
    venceEn: 123,
  };

  it("muestra el mail y cuándo vence el link, sin selector de rol ni botón de aceptar", () => {
    fila(sinConfirmar, false, { texto: "Vence en 18 h", vencido: false });

    expect(screen.getByText("lola@ejemplo.com")).toBeTruthy();
    expect(screen.getByText("Vence en 18 h")).toBeTruthy();
    expect(screen.queryByRole("combobox")).toBeNull();
    expect(screen.queryByRole("button", { name: "Aceptar" })).toBeNull();
  });

  it("un link vencido se muestra como vencido", () => {
    fila(sinConfirmar, false, { texto: "Venció hace 2 días", vencido: true });

    expect(screen.getByText("Venció hace 2 días")).toBeTruthy();
  });

  it("se puede descartar, con confirmación", async () => {
    vi.mocked(eliminarUsuario).mockResolvedValue();
    fila(sinConfirmar, false, { texto: "Vence en 18 h", vencido: false });

    fireEvent.click(screen.getByRole("button", { name: "Descartar" }));
    expect(eliminarUsuario).not.toHaveBeenCalled();
    expect(screen.getByText("¿Descartar?")).toBeTruthy();

    fireEvent.click(screen.getByRole("button", { name: "Sí" }));

    await waitFor(() => expect(eliminarUsuario).toHaveBeenCalledWith(5));
  });
});
