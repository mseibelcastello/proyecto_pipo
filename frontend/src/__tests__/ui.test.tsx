import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import Aviso from "@/components/ui/Aviso";
import Boton from "@/components/ui/Boton";
import CampoSelect from "@/components/ui/CampoSelect";
import CampoTexto from "@/components/ui/CampoTexto";
import ChipTipo from "@/components/productos/ChipTipo";

describe("Aviso", () => {
  it("un error se anuncia como alerta", () => {
    render(<Aviso variante="error">Falló</Aviso>);
    expect(screen.getByRole("alert")).toHaveTextContent("Falló");
  });

  it("un aviso ok se anuncia como estado", () => {
    render(<Aviso variante="ok">Listo</Aviso>);
    expect(screen.getByRole("status")).toHaveTextContent("Listo");
  });
});

describe("Boton", () => {
  it("es type=button por defecto para no enviar formularios", () => {
    render(<Boton>Ir</Boton>);
    expect(screen.getByRole("button", { name: "Ir" })).toHaveAttribute("type", "button");
  });

  it("aplica las clases de variante y tamaño", () => {
    render(
      <Boton variante="peligro" chico>
        Borrar
      </Boton>,
    );
    const boton = screen.getByRole("button", { name: "Borrar" });
    expect(boton).toHaveClass("btn", "btn-peligro", "btn-tabla");
  });

  it("la variante primaria no agrega clase extra", () => {
    render(<Boton>Ok</Boton>);
    expect(screen.getByRole("button")).toHaveClass("btn");
    expect(screen.getByRole("button").className).not.toContain("btn-primario");
  });

  it("ejecuta onClick y respeta disabled", async () => {
    const onClick = vi.fn();
    const user = userEvent.setup();
    const { rerender } = render(<Boton onClick={onClick}>Ir</Boton>);
    await user.click(screen.getByRole("button"));
    expect(onClick).toHaveBeenCalledOnce();

    rerender(
      <Boton onClick={onClick} disabled>
        Ir
      </Boton>,
    );
    await user.click(screen.getByRole("button"));
    expect(onClick).toHaveBeenCalledOnce();
  });
});

describe("CampoTexto", () => {
  it("informa los cambios y activa la etiqueta cuando hay valor", async () => {
    const onCambio = vi.fn();
    const user = userEvent.setup();
    const { rerender } = render(<CampoTexto id="n" etiqueta="Nombre" valor="" onCambio={onCambio} />);
    expect(screen.getByText("Nombre")).not.toHaveClass("active");

    await user.type(screen.getByLabelText("Nombre"), "a");
    expect(onCambio).toHaveBeenCalledWith("a");

    rerender(<CampoTexto id="n" etiqueta="Nombre" valor="a" onCambio={onCambio} />);
    expect(screen.getByText("Nombre")).toHaveClass("active");
  });

  it("muestra el error y lo asocia al campo", () => {
    render(<CampoTexto id="n" etiqueta="Nombre" valor="" onCambio={vi.fn()} error="Obligatorio" />);
    const campo = screen.getByLabelText("Nombre");
    expect(campo).toHaveAttribute("aria-invalid", "true");
    expect(campo).toHaveAccessibleDescription("Obligatorio");
  });

  it("sin error no marca el campo como inválido", () => {
    render(<CampoTexto id="n" etiqueta="Nombre" valor="" onCambio={vi.fn()} />);
    expect(screen.getByLabelText("Nombre")).toHaveAttribute("aria-invalid", "false");
  });

  it("soporta campos numéricos con paso", () => {
    render(<CampoTexto id="p" etiqueta="Precio" tipo="number" paso="0.01" valor="" onCambio={vi.fn()} />);
    expect(screen.getByLabelText("Precio")).toHaveAttribute("type", "number");
    expect(screen.getByLabelText("Precio")).toHaveAttribute("step", "0.01");
  });
});

describe("CampoSelect", () => {
  const opciones = [
    { valor: "A", etiqueta: "Opción A" },
    { valor: "B", etiqueta: "Opción B" },
  ];

  it("lista las opciones e informa la elegida", async () => {
    const onCambio = vi.fn();
    const user = userEvent.setup();
    render(<CampoSelect id="s" etiqueta="Letra" valor="A" opciones={opciones} onCambio={onCambio} />);

    expect(screen.getAllByRole("option")).toHaveLength(2);
    await user.selectOptions(screen.getByLabelText("Letra"), "B");
    expect(onCambio).toHaveBeenCalledWith("B");
  });

  it("muestra el error asociado al select", () => {
    render(<CampoSelect id="s" etiqueta="Letra" valor="A" opciones={opciones} onCambio={vi.fn()} error="Malo" />);
    expect(screen.getByLabelText("Letra")).toHaveAccessibleDescription("Malo");
  });
});

describe("ChipTipo", () => {
  it("muestra la etiqueta de cada tipo", () => {
    const { rerender } = render(<ChipTipo tipo="PIZZA" />);
    expect(screen.getByText("Pizza")).toBeInTheDocument();
    rerender(<ChipTipo tipo="EMPANADA" />);
    expect(screen.getByText("Empanada")).toBeInTheDocument();
  });
});
