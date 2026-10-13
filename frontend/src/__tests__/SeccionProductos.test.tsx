import { render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import SeccionProductos from "@/components/productos/SeccionProductos";
import * as api from "@/services/api";
import type { Producto } from "@/types/producto";

const muzza: Producto = { id: 1, nombre: "Muzzarella", precio: 9000, tipo: "PIZZA" };
const carne: Producto = { id: 2, nombre: "Empanada de carne", precio: 1800, tipo: "EMPANADA" };

async function conLista(productos: Producto[] = [muzza, carne]) {
  vi.spyOn(api, "getProductos").mockResolvedValue(productos);
  const user = userEvent.setup();
  render(<SeccionProductos />);
  await user.click(screen.getByRole("button", { name: /ver lista de productos/i }));
  await screen.findByRole("button", { name: /ocultar lista de productos/i });
  return user;
}

describe("SeccionProductos - lista", () => {
  it("empieza con la lista oculta y el formulario de alta", () => {
    render(<SeccionProductos />);
    expect(screen.getByText(/la lista está oculta/i)).toBeInTheDocument();
    expect(screen.getByRole("heading", { name: "Nuevo producto" })).toBeInTheDocument();
  });

  it("carga y muestra los productos con tipo y precio formateado", async () => {
    await conLista();

    const filas = screen.getAllByRole("row");
    expect(filas).toHaveLength(3); // encabezado + 2 productos
    expect(within(filas[1]).getByText("Muzzarella")).toBeInTheDocument();
    expect(within(filas[1]).getByText("Pizza")).toBeInTheDocument();
    expect(filas[1]).toHaveTextContent(/9\.000/);
    expect(within(filas[2]).getByText("Empanada")).toBeInTheDocument();
    expect(screen.getByRole("heading", { name: /productos/i })).toHaveTextContent("2");
  });

  it("permite ocultar la lista", async () => {
    const user = await conLista();

    await user.click(screen.getByRole("button", { name: /ocultar lista de productos/i }));

    expect(screen.queryByRole("table")).not.toBeInTheDocument();
    expect(screen.getByText(/la lista está oculta/i)).toBeInTheDocument();
  });

  it("indica cuando no hay productos", async () => {
    await conLista([]);
    expect(await screen.findByText(/todavía no hay productos/i)).toBeInTheDocument();
  });

  it("muestra un error si no puede cargar la lista y deja reintentar", async () => {
    const getProductos = vi.spyOn(api, "getProductos").mockRejectedValueOnce(new Error("caído"));
    const user = userEvent.setup();
    render(<SeccionProductos />);

    await user.click(screen.getByRole("button", { name: /ver lista de productos/i }));
    expect(await screen.findByRole("alert")).toHaveTextContent(/no se pudieron cargar/i);

    getProductos.mockResolvedValueOnce([muzza]);
    await user.click(screen.getByRole("button", { name: /ver lista de productos/i }));
    expect(await screen.findByText("Muzzarella")).toBeInTheDocument();
  });
});

describe("SeccionProductos - alta", () => {
  it("agrega el producto nuevo a la lista visible", async () => {
    const nuevo: Producto = { id: 3, nombre: "Fugazzeta", precio: 9500, tipo: "PIZZA" };
    vi.spyOn(api, "crearProducto").mockResolvedValue(nuevo);
    const user = await conLista();

    await user.type(screen.getByLabelText("Nombre"), "Fugazzeta");
    await user.type(screen.getByLabelText("Precio en pesos"), "9500");
    await user.click(screen.getByRole("button", { name: /agregar producto/i }));

    expect(await screen.findByRole("cell", { name: "Fugazzeta" })).toBeInTheDocument();
    expect(screen.getAllByRole("row")).toHaveLength(4);
  });
});

describe("SeccionProductos - edición", () => {
  it("abre el formulario con los datos y reemplaza el producto al guardar", async () => {
    const editado = { ...muzza, nombre: "Muzzarella especial", precio: 9900 };
    const actualizar = vi.spyOn(api, "actualizarProducto").mockResolvedValue(editado);
    const user = await conLista();

    await user.click(screen.getByRole("button", { name: "Editar Muzzarella" }));
    expect(screen.getByRole("heading", { name: "Editar producto" })).toBeInTheDocument();
    expect(screen.getByLabelText("Nombre")).toHaveValue("Muzzarella");

    await user.clear(screen.getByLabelText("Nombre"));
    await user.type(screen.getByLabelText("Nombre"), "Muzzarella especial");
    await user.clear(screen.getByLabelText("Precio en pesos"));
    await user.type(screen.getByLabelText("Precio en pesos"), "9900");
    await user.click(screen.getByRole("button", { name: /guardar cambios/i }));

    expect(actualizar).toHaveBeenCalledWith(1, { nombre: "Muzzarella especial", precio: 9900, tipo: "PIZZA" });
    expect(await screen.findByRole("cell", { name: "Muzzarella especial" })).toBeInTheDocument();
    expect(screen.queryByRole("cell", { name: "Muzzarella" })).not.toBeInTheDocument();
    expect(screen.getByRole("heading", { name: "Nuevo producto" })).toBeInTheDocument();
  });

  it("cancela la edición sin cambiar nada", async () => {
    const user = await conLista();

    await user.click(screen.getByRole("button", { name: "Editar Muzzarella" }));
    await user.click(screen.getByRole("button", { name: "Cancelar" }));

    expect(screen.getByRole("heading", { name: "Nuevo producto" })).toBeInTheDocument();
    expect(screen.getByRole("cell", { name: "Muzzarella" })).toBeInTheDocument();
  });

  it("cambia de producto al pulsar Editar en otro", async () => {
    const user = await conLista();

    await user.click(screen.getByRole("button", { name: "Editar Muzzarella" }));
    await user.click(screen.getByRole("button", { name: "Editar Empanada de carne" }));

    expect(screen.getByLabelText("Nombre")).toHaveValue("Empanada de carne");
    expect(screen.getByLabelText("Tipo")).toHaveValue("EMPANADA");
  });
});

describe("SeccionProductos - borrado", () => {
  it("pide confirmación y elimina el producto", async () => {
    const eliminar = vi.spyOn(api, "eliminarProducto").mockResolvedValue();
    const user = await conLista();

    await user.click(screen.getByRole("button", { name: "Eliminar Muzzarella" }));
    expect(screen.getByText("¿Eliminar?")).toBeInTheDocument();
    expect(eliminar).not.toHaveBeenCalled();

    await user.click(screen.getByRole("button", { name: "Sí, eliminar" }));

    expect(eliminar).toHaveBeenCalledWith(1);
    expect(screen.queryByRole("cell", { name: "Muzzarella" })).not.toBeInTheDocument();
    expect(screen.getAllByRole("row")).toHaveLength(2);
  });

  it("no elimina si se responde No", async () => {
    const eliminar = vi.spyOn(api, "eliminarProducto").mockResolvedValue();
    const user = await conLista();

    await user.click(screen.getByRole("button", { name: "Eliminar Muzzarella" }));
    await user.click(screen.getByRole("button", { name: "No" }));

    expect(eliminar).not.toHaveBeenCalled();
    expect(screen.getByRole("cell", { name: "Muzzarella" })).toBeInTheDocument();
    expect(screen.queryByText("¿Eliminar?")).not.toBeInTheDocument();
  });

  it("muestra un error y conserva el producto si falla el borrado", async () => {
    vi.spyOn(api, "eliminarProducto").mockRejectedValue(new Error("500"));
    const user = await conLista();

    await user.click(screen.getByRole("button", { name: "Eliminar Muzzarella" }));
    await user.click(screen.getByRole("button", { name: "Sí, eliminar" }));

    expect(await screen.findByRole("alert")).toHaveTextContent(/no se pudo eliminar/i);
    expect(screen.getByRole("cell", { name: "Muzzarella" })).toBeInTheDocument();
  });

  it("cierra la edición si se elimina el producto que se estaba editando", async () => {
    vi.spyOn(api, "eliminarProducto").mockResolvedValue();
    const user = await conLista();

    await user.click(screen.getByRole("button", { name: "Editar Muzzarella" }));
    await user.click(screen.getByRole("button", { name: "Eliminar Muzzarella" }));
    await user.click(screen.getByRole("button", { name: "Sí, eliminar" }));

    expect(screen.getByRole("heading", { name: "Nuevo producto" })).toBeInTheDocument();
  });
});
