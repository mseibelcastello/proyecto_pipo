import { cleanup, fireEvent, render, screen, waitFor } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { actualizarProducto, crearProducto, eliminarProducto } from "@/services/api";
import type { Producto } from "@/types/producto";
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

beforeEach(() => vi.clearAllMocks());
afterEach(cleanup);

const fila = (nombre: string) => screen.getByRole("button", { name: new RegExp(nombre) });

describe("PanelProductos: la lista", () => {
  it("muestra cada producto como un recuadro con su tipo y su precio, sin botones de acción ni stock", () => {
    render(<PanelProductos productos={[muzza, carne]} />);

    expect(fila("Muzzarella")).toBeTruthy();
    expect(screen.getByText("Pizza")).toBeTruthy();
    expect(screen.getByText("Empanada de carne")).toBeTruthy();
    expect(screen.queryByRole("button", { name: /^Editar/ })).toBeNull();
    expect(screen.queryByRole("button", { name: /^Eliminar/ })).toBeNull();
    expect(screen.queryByText(/stock|Quedan|Agotado/i)).toBeNull();
  });

  it("sin productos explica cómo cargar el primero", () => {
    render(<PanelProductos productos={[]} />);

    expect(screen.getByText(/Todavía no hay productos/)).toBeTruthy();
  });
});

describe("PanelProductos: desplegar un producto", () => {
  it("tocar el recuadro lo despliega con su detalle ya cargado en el formulario", () => {
    render(<PanelProductos productos={[muzza, carne]} />);
    expect(fila("Muzzarella").getAttribute("aria-expanded")).toBe("false");

    fireEvent.click(fila("Muzzarella"));

    expect(fila("Muzzarella").getAttribute("aria-expanded")).toBe("true");
    expect((screen.getByLabelText("Nombre") as HTMLInputElement).value).toBe("Muzzarella");
    expect((screen.getByLabelText("Precio en pesos") as HTMLInputElement).value).toBe("9000");
    expect(screen.getByRole("button", { name: "Eliminar producto" })).toBeTruthy();
  });

  it("tocarlo de nuevo lo cierra", () => {
    render(<PanelProductos productos={[muzza]} />);

    fireEvent.click(fila("Muzzarella"));
    fireEvent.click(fila("Muzzarella"));

    expect(screen.queryByLabelText("Nombre")).toBeNull();
  });

  it("solo hay un producto desplegado a la vez", () => {
    render(<PanelProductos productos={[muzza, carne]} />);

    fireEvent.click(fila("Muzzarella"));
    fireEvent.click(fila("Empanada de carne"));

    expect(fila("Muzzarella").getAttribute("aria-expanded")).toBe("false");
    expect((screen.getByLabelText("Nombre") as HTMLInputElement).value).toBe("Empanada de carne");
  });

  it("Cancelar cierra el detalle sin guardar nada", () => {
    render(<PanelProductos productos={[muzza]} />);

    fireEvent.click(fila("Muzzarella"));
    fireEvent.click(screen.getByRole("button", { name: "Cancelar" }));

    expect(actualizarProducto).not.toHaveBeenCalled();
    expect(screen.queryByLabelText("Nombre")).toBeNull();
  });
});

describe("PanelProductos: editar", () => {
  it("guarda los cambios, cierra el detalle y avisa", async () => {
    vi.mocked(actualizarProducto).mockResolvedValue({ ...muzza, precio: 9500 });
    render(<PanelProductos productos={[muzza]} />);

    fireEvent.click(fila("Muzzarella"));
    fireEvent.change(screen.getByLabelText("Precio en pesos"), { target: { value: "9500" } });
    fireEvent.click(screen.getByRole("button", { name: "Guardar cambios" }));

    await waitFor(() =>
      expect(actualizarProducto).toHaveBeenCalledWith(1, { nombre: "Muzzarella", precio: 9500, tipo: "PIZZA" }),
    );
    expect(await screen.findByText('"Muzzarella" se guardó')).toBeTruthy();
    expect(refrescar).toHaveBeenCalled();
    expect(screen.queryByLabelText("Nombre")).toBeNull();
  });
});

describe("PanelProductos: eliminar", () => {
  const abrir = () => {
    render(<PanelProductos productos={[muzza]} />);
    fireEvent.click(fila("Muzzarella"));
  };

  it("pide confirmación dentro del detalle y recién ahí elimina", async () => {
    vi.mocked(eliminarProducto).mockResolvedValue();
    abrir();

    fireEvent.click(screen.getByRole("button", { name: "Eliminar producto" }));
    expect(eliminarProducto).not.toHaveBeenCalled();
    expect(screen.getByText(/para siempre/)).toBeTruthy();

    fireEvent.click(screen.getByRole("button", { name: "Sí, eliminar" }));

    await waitFor(() => expect(eliminarProducto).toHaveBeenCalledWith(1));
    expect(await screen.findByText('"Muzzarella" se eliminó')).toBeTruthy();
    expect(refrescar).toHaveBeenCalled();
  });

  it("se puede arrepentir", () => {
    abrir();

    fireEvent.click(screen.getByRole("button", { name: "Eliminar producto" }));
    fireEvent.click(screen.getByRole("button", { name: "No" }));

    expect(eliminarProducto).not.toHaveBeenCalled();
    expect(screen.getByRole("button", { name: "Eliminar producto" })).toBeTruthy();
  });

  it("si no se puede eliminar muestra el error y deja el detalle abierto", async () => {
    vi.mocked(eliminarProducto).mockRejectedValue(new Error("500"));
    abrir();

    fireEvent.click(screen.getByRole("button", { name: "Eliminar producto" }));
    fireEvent.click(screen.getByRole("button", { name: "Sí, eliminar" }));

    expect(await screen.findByText("No se pudo eliminar el producto. Probá de nuevo.")).toBeTruthy();
    expect(refrescar).not.toHaveBeenCalled();
    expect(screen.getByLabelText("Nombre")).toBeTruthy();
  });
});

describe("PanelProductos: agregar", () => {
  it("el botón de arriba abre el formulario, crea el producto y avisa", async () => {
    vi.mocked(crearProducto).mockResolvedValue({ id: 3, nombre: "Fugazzeta", precio: 9500, tipo: "PIZZA" });
    render(<PanelProductos productos={[muzza]} />);

    fireEvent.click(screen.getByRole("button", { name: "Agregar producto" }));
    expect(screen.getByText("Producto nuevo")).toBeTruthy();
    fireEvent.change(screen.getByLabelText("Nombre"), { target: { value: "Fugazzeta" } });
    fireEvent.change(screen.getByLabelText("Precio en pesos"), { target: { value: "9500" } });
    fireEvent.submit(screen.getByLabelText("Nombre").closest("form") as HTMLFormElement);

    await waitFor(() => expect(crearProducto).toHaveBeenCalledWith({ nombre: "Fugazzeta", precio: 9500, tipo: "PIZZA" }));
    expect(await screen.findByText('"Fugazzeta" se agregó')).toBeTruthy();
    expect(refrescar).toHaveBeenCalled();
  });

  it("abrir el formulario de producto nuevo cierra el producto que estaba desplegado", () => {
    render(<PanelProductos productos={[muzza]} />);

    fireEvent.click(fila("Muzzarella"));
    fireEvent.click(screen.getByRole("button", { name: "Agregar producto" }));

    expect(fila("Muzzarella").getAttribute("aria-expanded")).toBe("false");
    expect(screen.getByText("Producto nuevo")).toBeTruthy();
  });

  it("el botón de arriba cierra el formulario de producto nuevo", () => {
    render(<PanelProductos productos={[muzza]} />);

    fireEvent.click(screen.getByRole("button", { name: "Agregar producto" }));
    fireEvent.click(screen.getByRole("button", { name: "Cerrar" }));

    expect(screen.queryByText("Producto nuevo")).toBeNull();
  });
});
