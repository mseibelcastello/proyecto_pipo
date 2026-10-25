import { cleanup, fireEvent, render, screen, waitFor } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { actualizarProducto, crearProducto, eliminarProducto } from "@/services/api";
import type { Producto } from "@/types/producto";
import type { StockItem } from "@/types/stock";
import PanelProductos from "./PanelProductos";

const refrescar = vi.fn();

vi.mock("next/navigation", () => ({ useRouter: () => ({ refresh: refrescar }) }));
vi.mock("@/services/api", async (importar) => ({
  ...(await importar<typeof import("@/services/api")>()),
  crearProducto: vi.fn(),
  actualizarProducto: vi.fn(),
  eliminarProducto: vi.fn(),
}));

const muzza: Producto = { id: 1, nombre: "Muzzarella", precio: 9000, tipo: "PIZZA" };
const carne: Producto = { id: 2, nombre: "Empanada de carne", precio: 1800, tipo: "EMPANADA" };

const stock = (productoId: number, inicial: number, disponible: number): StockItem => ({
  productoId,
  nombre: "x",
  tipo: "PIZZA",
  fecha: "2026-10-24",
  cantidadInicial: inicial,
  cantidadDisponible: disponible,
});

beforeEach(() => vi.clearAllMocks());
afterEach(cleanup);

describe("PanelProductos", () => {
  it("muestra cada producto con su precio y cuánto stock queda hoy", () => {
    render(<PanelProductos productos={[muzza, carne]} stock={[stock(1, 20, 14), stock(2, 0, 0)]} />);

    expect(screen.getByText("Muzzarella")).toBeTruthy();
    expect(screen.getByText("Quedan 14 de 20")).toBeTruthy();
    expect(screen.getByText("Sin stock cargado hoy")).toBeTruthy();
  });

  it("avisa cuando un producto se agotó", () => {
    render(<PanelProductos productos={[muzza]} stock={[stock(1, 20, 0)]} />);

    expect(screen.getByText("Agotado hoy")).toBeTruthy();
  });

  it("sin productos explica cómo cargar el primero", () => {
    render(<PanelProductos productos={[]} stock={[]} />);

    expect(screen.getByText(/Todavía no hay productos/)).toBeTruthy();
  });

  it("agregar abre el formulario arriba, crea el producto y avisa", async () => {
    vi.mocked(crearProducto).mockResolvedValue({ id: 3, nombre: "Fugazzeta", precio: 9500, tipo: "PIZZA" });
    render(<PanelProductos productos={[muzza]} stock={[]} />);

    fireEvent.click(screen.getByRole("button", { name: "Agregar producto" }));
    expect(screen.getByText("Producto nuevo")).toBeTruthy();
    fireEvent.change(screen.getByLabelText("Nombre"), { target: { value: "Fugazzeta" } });
    fireEvent.change(screen.getByLabelText("Precio en pesos"), { target: { value: "9500" } });
    fireEvent.submit(screen.getByLabelText("Nombre").closest("form") as HTMLFormElement);

    await waitFor(() => expect(crearProducto).toHaveBeenCalledWith({ nombre: "Fugazzeta", precio: 9500, tipo: "PIZZA" }));
    expect(await screen.findByText('"Fugazzeta" se agregó')).toBeTruthy();
    expect(refrescar).toHaveBeenCalled();
  });

  it("el botón de arriba cierra el formulario de producto nuevo", () => {
    render(<PanelProductos productos={[muzza]} stock={[]} />);

    fireEvent.click(screen.getByRole("button", { name: "Agregar producto" }));
    fireEvent.click(screen.getByRole("button", { name: "Cerrar" }));

    expect(screen.queryByText("Producto nuevo")).toBeNull();
  });
});

describe("FilaProductoEditable dentro del panel", () => {
  it("Editar abre la fila con el formulario, guarda y avisa que se guardó", async () => {
    vi.mocked(actualizarProducto).mockResolvedValue({ ...muzza, precio: 9500 });
    render(<PanelProductos productos={[muzza]} stock={[]} />);

    fireEvent.click(screen.getByRole("button", { name: "Editar Muzzarella" }));
    expect(screen.getByText("Editando: Muzzarella")).toBeTruthy();
    fireEvent.change(screen.getByLabelText("Precio en pesos"), { target: { value: "9500" } });
    fireEvent.click(screen.getByRole("button", { name: "Guardar cambios" }));

    await waitFor(() => expect(actualizarProducto).toHaveBeenCalledWith(1, { nombre: "Muzzarella", precio: 9500, tipo: "PIZZA" }));
    expect(await screen.findByText('"Muzzarella" se guardó')).toBeTruthy();
    expect(refrescar).toHaveBeenCalled();
    expect(screen.queryByText("Editando: Muzzarella")).toBeNull();
  });

  it("Cancelar cierra el formulario sin guardar nada", () => {
    render(<PanelProductos productos={[muzza]} stock={[]} />);

    fireEvent.click(screen.getByRole("button", { name: "Editar Muzzarella" }));
    fireEvent.click(screen.getByRole("button", { name: "Cancelar" }));

    expect(actualizarProducto).not.toHaveBeenCalled();
    expect(screen.queryByText("Editando: Muzzarella")).toBeNull();
  });

  it("Eliminar pide confirmación en la misma fila y recién ahí elimina", async () => {
    vi.mocked(eliminarProducto).mockResolvedValue();
    render(<PanelProductos productos={[muzza]} stock={[]} />);

    fireEvent.click(screen.getByRole("button", { name: "Eliminar Muzzarella" }));
    expect(eliminarProducto).not.toHaveBeenCalled();
    expect(screen.getByText("¿Eliminar para siempre?")).toBeTruthy();

    fireEvent.click(screen.getByRole("button", { name: "Sí, eliminar" }));

    await waitFor(() => expect(eliminarProducto).toHaveBeenCalledWith(1));
    expect(await screen.findByText('"Muzzarella" se eliminó')).toBeTruthy();
    expect(refrescar).toHaveBeenCalled();
  });

  it("se puede arrepentir de eliminar", () => {
    render(<PanelProductos productos={[muzza]} stock={[]} />);

    fireEvent.click(screen.getByRole("button", { name: "Eliminar Muzzarella" }));
    fireEvent.click(screen.getByRole("button", { name: "No" }));

    expect(eliminarProducto).not.toHaveBeenCalled();
    expect(screen.getByRole("button", { name: "Editar Muzzarella" })).toBeTruthy();
  });

  it("si no se puede eliminar muestra el error y deja la fila", async () => {
    vi.mocked(eliminarProducto).mockRejectedValue(new Error("500"));
    render(<PanelProductos productos={[muzza]} stock={[]} />);

    fireEvent.click(screen.getByRole("button", { name: "Eliminar Muzzarella" }));
    fireEvent.click(screen.getByRole("button", { name: "Sí, eliminar" }));

    expect(await screen.findByText("No se pudo eliminar el producto. Probá de nuevo.")).toBeTruthy();
    expect(refrescar).not.toHaveBeenCalled();
  });
});
