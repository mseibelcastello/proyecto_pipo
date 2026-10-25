import { cleanup, fireEvent, render, screen } from "@testing-library/react";
import { useState } from "react";
import { afterEach, describe, expect, it } from "vitest";
import { MAXIMO_STOCK } from "@/lib/stock";
import ControlCantidad from "./ControlCantidad";

afterEach(cleanup);

// Un contenedor con estado, como se usa de verdad.
function Con({ inicial = 20, minimo, atajos }: { inicial?: number; minimo?: number; atajos?: number[] }) {
  const [valor, setValor] = useState(inicial);
  return <ControlCantidad id="c" etiqueta="Muzzarella" valor={valor} onCambio={setValor} minimo={minimo} atajos={atajos} />;
}

const numero = () => screen.getByLabelText("Cantidad de Muzzarella") as HTMLInputElement;

describe("ControlCantidad", () => {
  it("+ y − suman y restan de a una", () => {
    render(<Con />);

    fireEvent.click(screen.getByRole("button", { name: "Una unidad más de Muzzarella" }));
    expect(numero().value).toBe("21");

    fireEvent.click(screen.getByRole("button", { name: "Una unidad menos de Muzzarella" }));
    fireEvent.click(screen.getByRole("button", { name: "Una unidad menos de Muzzarella" }));
    expect(numero().value).toBe("19");
  });

  it("los atajos suman de a varias unidades", () => {
    render(<Con inicial={0} atajos={[6, 12, 24]} />);

    fireEvent.click(screen.getByRole("button", { name: "Sumar 12 a Muzzarella" }));
    fireEvent.click(screen.getByRole("button", { name: "Sumar 6 a Muzzarella" }));

    expect(numero().value).toBe("18");
  });

  it("sin atajos no muestra ese grupo", () => {
    render(<Con />);

    expect(screen.queryByRole("group", { name: "Sumar de a varias" })).toBeNull();
  });

  it("se puede escribir el número y solo cuentan los dígitos", () => {
    render(<Con />);

    fireEvent.change(numero(), { target: { value: "4x5" } });
    expect(numero().value).toBe("45");

    fireEvent.change(numero(), { target: { value: "" } });
    expect(numero().value).toBe("0");
  });

  it("usa el teclado numérico del celular y no el campo type=number", () => {
    render(<Con />);

    expect(numero().type).toBe("text");
    expect(numero().getAttribute("inputmode")).toBe("numeric");
  });

  it("no baja del mínimo: lo ya vendido no se puede des-cargar", () => {
    render(<Con inicial={8} minimo={6} />);

    fireEvent.change(numero(), { target: { value: "2" } });
    expect(numero().value).toBe("6");

    const menos = screen.getByRole("button", { name: "Una unidad menos de Muzzarella" }) as HTMLButtonElement;
    expect(menos.disabled).toBe(true);
  });

  it("no pasa el máximo que acepta el backend", () => {
    render(<Con inicial={MAXIMO_STOCK - 1} atajos={[10]} />);

    fireEvent.click(screen.getByRole("button", { name: "Sumar 10 a Muzzarella" }));

    expect(numero().value).toBe(String(MAXIMO_STOCK));
    expect((screen.getByRole("button", { name: "Una unidad más de Muzzarella" }) as HTMLButtonElement).disabled).toBe(true);
  });
});
