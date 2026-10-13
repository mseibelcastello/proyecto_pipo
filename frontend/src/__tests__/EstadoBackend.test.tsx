import { render, screen } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";
import EstadoBackend from "@/components/layout/EstadoBackend";
import * as api from "@/services/api";

// Es un componente de servidor asíncrono: se invoca como función y se renderiza su resultado.
async function renderizar() {
  render(await EstadoBackend());
}

describe("EstadoBackend", () => {
  it("muestra que el backend está conectado", async () => {
    vi.spyOn(api, "getPing").mockResolvedValue({ status: "ok" });
    await renderizar();
    expect(screen.getByText("Backend conectado")).toBeInTheDocument();
  });

  it("muestra el estado si no es ok", async () => {
    vi.spyOn(api, "getPing").mockResolvedValue({ status: "degradado" });
    await renderizar();
    expect(screen.getByText("Backend: degradado")).toBeInTheDocument();
  });

  it("muestra el error si el backend no responde", async () => {
    vi.spyOn(api, "getPing").mockRejectedValue(new Error("caído"));
    await renderizar();
    expect(screen.getByText("Sin conexión con el backend")).toBeInTheDocument();
  });
});
