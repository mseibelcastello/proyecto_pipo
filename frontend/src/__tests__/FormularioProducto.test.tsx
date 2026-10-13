import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import FormularioProducto from "@/components/productos/FormularioProducto";
import * as api from "@/services/api";
import type { Producto } from "@/types/producto";

const existente: Producto = { id: 4, nombre: "Napolitana", precio: 10500, tipo: "PIZZA" };

describe("FormularioProducto (alta)", () => {
  it("crea un producto, avisa y limpia los campos", async () => {
    const creado: Producto = { id: 9, nombre: "Fugazzeta", precio: 9500.5, tipo: "PIZZA" };
    const crear = vi.spyOn(api, "crearProducto").mockResolvedValue(creado);
    const onGuardado = vi.fn();
    const user = userEvent.setup();
    render(<FormularioProducto onGuardado={onGuardado} />);

    await user.type(screen.getByLabelText("Nombre"), "Fugazzeta");
    await user.type(screen.getByLabelText("Precio en pesos"), "9500.5");
    await user.click(screen.getByRole("button", { name: /agregar producto/i }));

    expect(crear).toHaveBeenCalledWith({ nombre: "Fugazzeta", precio: 9500.5, tipo: "PIZZA" });
    expect(onGuardado).toHaveBeenCalledWith(creado);
    expect(await screen.findByRole("status")).toHaveTextContent('Producto "Fugazzeta" creado');
    expect(screen.getByLabelText("Nombre")).toHaveValue("");
    expect(screen.getByLabelText("Precio en pesos")).toHaveValue(null);
  });

  it("envía el tipo elegido", async () => {
    const crear = vi
      .spyOn(api, "crearProducto")
      .mockResolvedValue({ id: 1, nombre: "Carne", precio: 1800, tipo: "EMPANADA" });
    const user = userEvent.setup();
    render(<FormularioProducto onGuardado={vi.fn()} />);

    await user.type(screen.getByLabelText("Nombre"), "Carne");
    await user.type(screen.getByLabelText("Precio en pesos"), "1800");
    await user.selectOptions(screen.getByLabelText("Tipo"), "EMPANADA");
    await user.click(screen.getByRole("button", { name: /agregar producto/i }));

    expect(crear).toHaveBeenCalledWith({ nombre: "Carne", precio: 1800, tipo: "EMPANADA" });
  });

  it("envía precio null si el campo está vacío", async () => {
    const crear = vi.spyOn(api, "crearProducto").mockRejectedValue(new api.ErrorValidacion({}));
    const user = userEvent.setup();
    render(<FormularioProducto onGuardado={vi.fn()} />);

    await user.click(screen.getByRole("button", { name: /agregar producto/i }));

    expect(crear).toHaveBeenCalledWith({ nombre: "", precio: null, tipo: "PIZZA" });
  });

  it("muestra los errores de validación junto a cada campo", async () => {
    vi.spyOn(api, "crearProducto").mockRejectedValue(
      new api.ErrorValidacion({
        nombre: "El nombre es obligatorio",
        precio: "El precio es obligatorio",
        tipo: "El tipo es obligatorio",
      }),
    );
    const onGuardado = vi.fn();
    const user = userEvent.setup();
    render(<FormularioProducto onGuardado={onGuardado} />);

    await user.click(screen.getByRole("button", { name: /agregar producto/i }));

    expect(await screen.findByText("El nombre es obligatorio")).toBeInTheDocument();
    expect(screen.getByText("El precio es obligatorio")).toBeInTheDocument();
    expect(screen.getByText("El tipo es obligatorio")).toBeInTheDocument();
    expect(screen.getByLabelText("Nombre")).toHaveAttribute("aria-invalid", "true");
    expect(onGuardado).not.toHaveBeenCalled();
  });

  it("muestra el error general del backend", async () => {
    vi.spyOn(api, "crearProducto").mockRejectedValue(
      new api.ErrorValidacion({ general: "El cuerpo de la petición no es válido" }),
    );
    const user = userEvent.setup();
    render(<FormularioProducto onGuardado={vi.fn()} />);

    await user.click(screen.getByRole("button", { name: /agregar producto/i }));

    expect(await screen.findByRole("alert")).toHaveTextContent("El cuerpo de la petición no es válido");
  });

  it("avisa si el backend no está disponible", async () => {
    vi.spyOn(api, "crearProducto").mockRejectedValue(new Error("fallo de red"));
    const user = userEvent.setup();
    render(<FormularioProducto onGuardado={vi.fn()} />);

    await user.click(screen.getByRole("button", { name: /agregar producto/i }));

    expect(await screen.findByRole("status")).toHaveTextContent("No se pudo guardar el producto");
  });

  it("deshabilita el botón mientras guarda", async () => {
    let resolver!: (p: Producto) => void;
    vi.spyOn(api, "crearProducto").mockReturnValue(new Promise((r) => (resolver = r)));
    const user = userEvent.setup();
    render(<FormularioProducto onGuardado={vi.fn()} />);

    await user.click(screen.getByRole("button", { name: /agregar producto/i }));

    expect(screen.getByRole("button", { name: /guardando/i })).toBeDisabled();
    resolver({ id: 1, nombre: "x", precio: 1, tipo: "PIZZA" });
    await waitFor(() => expect(screen.getByRole("button", { name: /agregar producto/i })).toBeEnabled());
  });

  it("no muestra el botón Cancelar", () => {
    render(<FormularioProducto onGuardado={vi.fn()} />);
    expect(screen.queryByRole("button", { name: "Cancelar" })).not.toBeInTheDocument();
  });
});

describe("FormularioProducto (edición)", () => {
  it("parte de los datos del producto", () => {
    render(<FormularioProducto producto={existente} onGuardado={vi.fn()} />);

    expect(screen.getByLabelText("Nombre")).toHaveValue("Napolitana");
    expect(screen.getByLabelText("Precio en pesos")).toHaveValue(10500);
    expect(screen.getByLabelText("Tipo")).toHaveValue("PIZZA");
    expect(screen.getByRole("button", { name: /guardar cambios/i })).toBeInTheDocument();
  });

  it("actualiza el producto y mantiene los campos", async () => {
    const actualizado = { ...existente, nombre: "Napolitana especial" };
    const actualizar = vi.spyOn(api, "actualizarProducto").mockResolvedValue(actualizado);
    const onGuardado = vi.fn();
    const user = userEvent.setup();
    render(<FormularioProducto producto={existente} onGuardado={onGuardado} />);

    await user.clear(screen.getByLabelText("Nombre"));
    await user.type(screen.getByLabelText("Nombre"), "Napolitana especial");
    await user.click(screen.getByRole("button", { name: /guardar cambios/i }));

    expect(actualizar).toHaveBeenCalledWith(4, { nombre: "Napolitana especial", precio: 10500, tipo: "PIZZA" });
    await waitFor(() => expect(onGuardado).toHaveBeenCalledWith(actualizado));
    expect(screen.queryByRole("status")).not.toBeInTheDocument();
  });

  it("muestra errores de validación al editar", async () => {
    vi.spyOn(api, "actualizarProducto").mockRejectedValue(
      new api.ErrorValidacion({ precio: "El precio debe ser mayor a cero" }),
    );
    const user = userEvent.setup();
    render(<FormularioProducto producto={existente} onGuardado={vi.fn()} />);

    await user.click(screen.getByRole("button", { name: /guardar cambios/i }));

    expect(await screen.findByText("El precio debe ser mayor a cero")).toBeInTheDocument();
  });

  it("llama a onCancelar", async () => {
    const onCancelar = vi.fn();
    const user = userEvent.setup();
    render(<FormularioProducto producto={existente} onGuardado={vi.fn()} onCancelar={onCancelar} />);

    await user.click(screen.getByRole("button", { name: "Cancelar" }));

    expect(onCancelar).toHaveBeenCalledOnce();
  });
});
