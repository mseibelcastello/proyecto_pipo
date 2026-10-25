import { cleanup, render, screen } from "@testing-library/react";
import { afterEach, describe, expect, it } from "vitest";
import PasosCuenta from "./PasosCuenta";

afterEach(cleanup);

describe("PasosCuenta", () => {
  it("marca como hechos los pasos anteriores y como actual solo el indicado", () => {
    render(<PasosCuenta actual={2} />);

    const pasos = screen.getAllByRole("listitem");
    expect(pasos).toHaveLength(3);
    expect(pasos[0].textContent).toContain("✓");
    expect(pasos[1].getAttribute("aria-current")).toBe("step");
    expect(pasos[2].getAttribute("aria-current")).toBeNull();
  });

  it("solo el paso actual muestra su explicación", () => {
    render(<PasosCuenta actual={3} />);

    expect(screen.getByText("Cuando lo haga, ya podés entrar.")).toBeTruthy();
    expect(screen.queryByText("Tocás el link que te mandamos.")).toBeNull();
  });

  it("los pasos hechos se anuncian como hechos a los lectores de pantalla", () => {
    render(<PasosCuenta actual={3} />);

    expect(screen.getAllByText("(hecho)")).toHaveLength(2);
  });
});
