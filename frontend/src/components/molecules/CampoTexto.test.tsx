import { cleanup, fireEvent, render, screen } from "@testing-library/react";
import { afterEach, describe, expect, it } from "vitest";
import CampoTexto from "./CampoTexto";

afterEach(cleanup);

describe("CampoTexto de contraseña", () => {
  const campo = () => render(<CampoTexto id="clave" etiqueta="Contraseña" tipo="password" valor="secreta" onCambio={() => undefined} />);

  it("oculta lo que se escribe y el ojito lo muestra y lo vuelve a ocultar", () => {
    campo();
    const entrada = screen.getByLabelText("Contraseña") as HTMLInputElement;
    expect(entrada.type).toBe("password");

    fireEvent.click(screen.getByRole("button", { name: "Mostrar contraseña" }));
    expect(entrada.type).toBe("text");
    expect(screen.getByRole("button", { name: "Ocultar contraseña" }).getAttribute("aria-pressed")).toBe("true");

    fireEvent.click(screen.getByRole("button", { name: "Ocultar contraseña" }));
    expect(entrada.type).toBe("password");
  });

  it("los campos que no son de contraseña no tienen ojito", () => {
    render(<CampoTexto id="nombre" etiqueta="Nombre" valor="" onCambio={() => undefined} />);

    expect(screen.queryByRole("button")).toBeNull();
  });
});
