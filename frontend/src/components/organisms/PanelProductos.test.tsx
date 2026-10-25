import { cleanup, fireEvent, render, screen, waitFor, within } from "@testing-library/react";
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
const panel = () => screen.getByRole("dialog");

describe("PanelProductos: la lista", () => {
  it("muestra cada producto como un recuadro con su tipo y su precio, sin botones de acción ni stock", () => {
    render(<PanelProductos productos={[muzza, carne]} />);

    expect(fila("Muzzarella")).toBeTruthy();
    expect(screen.getByText("Pizza")).toBeTruthy();
    expect(screen.getByText("Empanada de carne")).toBeTruthy();
    expect(screen.queryByRole("button", { name: /^Editar/ })).toBeNull();
    expect(screen.queryByRole("button", { name: /^Eliminar/ })).toBeNull();
    expect(screen.queryByText(/stock|Quedan|Agotado/i)).toBeNull();
    expect(screen.queryByRole("dialog")).toBeNull();
  });

  it("sin productos explica cómo cargar el primero", () => {
    render(<PanelProductos productos={[]} />);

    expect(screen.getByText(/Todavía no hay productos/)).toBeTruthy();
  });
});

describe("PanelProductos: el panel lateral", () => {
  it("tocar un producto abre su panel con solo ese producto y sus datos cargados", () => {
    render(<PanelProductos productos={[muzza, carne]} />);

    fireEvent.click(fila("Muzzarella"));

    expect(within(panel()).getByRole("heading", { name: "Muzzarella" })).toBeTruthy();
    expect((within(panel()).getByLabelText("Nombre") as HTMLInputElement).value).toBe("Muzzarella");
    expect((within(panel()).getByLabelText("Precio en pesos") as HTMLInputElement).value).toBe("9000");
    expect(within(panel()).queryByText("Empanada de carne")).toBeNull();
  });

  it("el botón de cerrar lo cierra sin guardar nada", () => {
    render(<PanelProductos productos={[muzza]} />);

    fireEvent.click(fila("Muzzarella"));
    fireEvent.click(within(panel()).getByRole("button", { name: "Cerrar" }));

    expect(screen.queryByRole("dialog")).toBeNull();
    expect(actualizarProducto).not.toHaveBeenCalled();
  });

  it("la tecla Escape lo cierra", () => {
    render(<PanelProductos productos={[muzza]} />);

    fireEvent.click(fila("Muzzarella"));
    fireEvent(panel(), new Event("cancel", { cancelable: true }));

    expect(screen.queryByRole("dialog")).toBeNull();
  });

  it("tocar el fondo oscuro lo cierra, pero tocar adentro del panel no", () => {
    render(<PanelProductos productos={[muzza]} />);

    fireEvent.click(fila("Muzzarella"));
    fireEvent.click(within(panel()).getByLabelText("Nombre"));
    expect(screen.queryByRole("dialog")).toBeTruthy();

    fireEvent.click(panel());
    expect(screen.queryByRole("dialog")).toBeNull();
  });

  it("al abrir otro producto el panel pasa a mostrar ese", () => {
    render(<PanelProductos productos={[muzza, carne]} />);

    fireEvent.click(fila("Muzzarella"));
    fireEvent.click(within(panel()).getByRole("button", { name: "Cerrar" }));
    fireEvent.click(fila("Empanada de carne"));

    expect((within(panel()).getByLabelText("Nombre") as HTMLInputElement).value).toBe("Empanada de carne");
  });

  it("todos los botones de acción del panel tienen el mismo tamaño (los mismos estilos)", () => {
    render(<PanelProductos productos={[muzza]} />);

    fireEvent.click(fila("Muzzarella"));
    const guardar = within(panel()).getByRole("button", { name: "Guardar cambios" });
    const eliminar = within(panel()).getByRole("button", { name: "Eliminar producto" });

    const tamano = (boton: HTMLElement) => boton.className.split(" ").filter((c) => /grande|bloque/.test(c)).sort();
    expect(tamano(guardar)).toEqual(tamano(eliminar));
    expect(tamano(guardar).length).toBe(2);
  });
});

describe("PanelProductos: editar", () => {
  it("guarda los cambios, cierra el panel y avisa", async () => {
    vi.mocked(actualizarProducto).mockResolvedValue({ ...muzza, precio: 9500 });
    render(<PanelProductos productos={[muzza]} />);

    fireEvent.click(fila("Muzzarella"));
    fireEvent.change(within(panel()).getByLabelText("Precio en pesos"), { target: { value: "9500" } });
    fireEvent.click(within(panel()).getByRole("button", { name: "Guardar cambios" }));

    await waitFor(() =>
      expect(actualizarProducto).toHaveBeenCalledWith(1, { nombre: "Muzzarella", precio: 9500, tipo: "PIZZA" }),
    );
    expect(await screen.findByText('"Muzzarella" se guardó')).toBeTruthy();
    expect(refrescar).toHaveBeenCalled();
    expect(screen.queryByRole("dialog")).toBeNull();
  });
});

describe("PanelProductos: eliminar", () => {
  const abrir = () => {
    render(<PanelProductos productos={[muzza]} />);
    fireEvent.click(fila("Muzzarella"));
  };

  it("pide confirmación dentro del panel y recién ahí elimina", async () => {
    vi.mocked(eliminarProducto).mockResolvedValue();
    abrir();

    fireEvent.click(within(panel()).getByRole("button", { name: "Eliminar producto" }));
    expect(eliminarProducto).not.toHaveBeenCalled();
    expect(within(panel()).getByText(/para siempre/)).toBeTruthy();

    fireEvent.click(within(panel()).getByRole("button", { name: "Sí, eliminar" }));

    await waitFor(() => expect(eliminarProducto).toHaveBeenCalledWith(1));
    expect(await screen.findByText('"Muzzarella" se eliminó')).toBeTruthy();
    expect(refrescar).toHaveBeenCalled();
  });

  it("se puede arrepentir", () => {
    abrir();

    fireEvent.click(within(panel()).getByRole("button", { name: "Eliminar producto" }));
    fireEvent.click(within(panel()).getByRole("button", { name: "No, volver" }));

    expect(eliminarProducto).not.toHaveBeenCalled();
    expect(within(panel()).getByRole("button", { name: "Eliminar producto" })).toBeTruthy();
  });

  it("si no se puede eliminar muestra el error y deja el panel abierto", async () => {
    vi.mocked(eliminarProducto).mockRejectedValue(new Error("500"));
    abrir();

    fireEvent.click(within(panel()).getByRole("button", { name: "Eliminar producto" }));
    fireEvent.click(within(panel()).getByRole("button", { name: "Sí, eliminar" }));

    expect(await screen.findByText("No se pudo eliminar el producto. Probá de nuevo.")).toBeTruthy();
    expect(refrescar).not.toHaveBeenCalled();
    expect(screen.queryByRole("dialog")).toBeTruthy();
  });
});

describe("PanelProductos: agregar", () => {
  it("el botón de arriba abre el mismo panel vacío, crea el producto y avisa", async () => {
    vi.mocked(crearProducto).mockResolvedValue({ id: 3, nombre: "Fugazzeta", precio: 9500, tipo: "PIZZA" });
    render(<PanelProductos productos={[muzza]} />);

    fireEvent.click(screen.getByRole("button", { name: "Agregar producto" }));
    expect(within(panel()).getByRole("heading", { name: "Producto nuevo" })).toBeTruthy();
    expect(within(panel()).queryByRole("button", { name: "Eliminar producto" })).toBeNull();
    fireEvent.change(within(panel()).getByLabelText("Nombre"), { target: { value: "Fugazzeta" } });
    fireEvent.change(within(panel()).getByLabelText("Precio en pesos"), { target: { value: "9500" } });
    fireEvent.submit(within(panel()).getByLabelText("Nombre").closest("form") as HTMLFormElement);

    await waitFor(() => expect(crearProducto).toHaveBeenCalledWith({ nombre: "Fugazzeta", precio: 9500, tipo: "PIZZA" }));
    expect(await screen.findByText('"Fugazzeta" se agregó')).toBeTruthy();
    expect(refrescar).toHaveBeenCalled();
    expect(screen.queryByRole("dialog")).toBeNull();
  });
});
