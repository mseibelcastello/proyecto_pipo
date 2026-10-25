import { cleanup, render, screen } from "@testing-library/react";
import { afterEach, describe, expect, it } from "vitest";
import type { Producto } from "@/types/producto";
import ProductoResumen from "./ProductoResumen";

afterEach(cleanup);

const producto: Producto = { id: 1, nombre: "Muzzarella", tipo: "PIZZA", precio: 8500 };

describe("ProductoResumen", () => {
  it("muestra el nombre, el tipo y el precio", () => {
    render(<ProductoResumen producto={producto} />);

    expect(screen.getByText("Muzzarella")).toBeTruthy();
    expect(screen.getByText("Pizza")).toBeTruthy();
    expect(screen.getByText(/8\.500/)).toBeTruthy();
  });
});
