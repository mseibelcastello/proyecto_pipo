import { cleanup, fireEvent, render, screen } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import type { StockItem } from "@/types/stock";
import TarjetaStock from "./TarjetaStock";

afterEach(cleanup);

const item = (inicial: number, disponible: number): StockItem => ({
  productoId: 1,
  nombre: "Muzzarella",
  tipo: "PIZZA",
  fecha: "2026-10-24",
  cantidadInicial: inicial,
  cantidadDisponible: disponible,
});

describe("TarjetaStock", () => {
  it("al tocarla avisa que se la eligió", () => {
    const alElegir = vi.fn();
    render(<TarjetaStock item={item(20, 14)} activa={false} onElegir={alElegir} />);

    fireEvent.click(screen.getByRole("button"));

    expect(alElegir).toHaveBeenCalledOnce();
  });

  it("la barra refleja lo que queda, sin usar estilos en línea (la CSP no los permite)", () => {
    const { container } = render(<TarjetaStock item={item(20, 5)} activa={false} onElegir={() => undefined} />);

    const barra = screen.getByRole("progressbar", { name: /Quedan 5 de 20/ }) as HTMLProgressElement;
    expect(barra.value).toBe(5);
    expect(barra.max).toBe(20);
    expect(container.querySelector("[style]")).toBeNull();
  });

  it("sin cargar no muestra números ni barra", () => {
    render(<TarjetaStock item={item(0, 0)} activa={false} onElegir={() => undefined} />);

    expect(screen.getByText("Tocá para cargar")).toBeTruthy();
    expect(screen.queryByRole("progressbar")).toBeNull();
  });
});
