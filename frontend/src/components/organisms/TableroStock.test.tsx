import { cleanup, fireEvent, render, screen, waitFor, within } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { copiarStockDeAyer, ErrorValidacion, guardarStock } from "@/services/api";
import type { StockItem } from "@/types/stock";
import TableroStock from "./TableroStock";

vi.mock("@/services/api", async (importar) => ({
  ...(await importar<typeof import("@/services/api")>()),
  guardarStock: vi.fn(),
  copiarStockDeAyer: vi.fn(),
}));

const item = (
  productoId: number,
  nombre: string,
  tipo: StockItem["tipo"],
  inicial: number,
  disponible = inicial,
): StockItem => ({ productoId, nombre, tipo, fecha: "2026-10-24", cantidadInicial: inicial, cantidadDisponible: disponible });

const muzza = item(1, "Muzzarella", "PIZZA", 20, 14);
const napo = item(2, "Napolitana", "PIZZA", 10);
const carne = item(3, "Empanada de carne", "EMPANADA", 0);

const FECHA = "sábado, 24 de octubre de 2026";
const tablero = (stock: StockItem[]) => render(<TableroStock stock={stock} fecha={FECHA} />);
const tarjeta = (nombre: string) => screen.getByRole("button", { name: new RegExp(nombre) });
const panel = () => screen.getByRole("dialog");

beforeEach(() => vi.clearAllMocks());
afterEach(cleanup);

describe("TableroStock: el tablero", () => {
  it("muestra la fecha, una tarjeta por producto y lo que queda de cada uno", () => {
    tablero([muzza, napo, carne]);

    expect(screen.getByText(FECHA)).toBeTruthy();
    expect(tarjeta("Muzzarella").textContent).toContain("14");
    expect(tarjeta("Muzzarella").textContent).toContain("quedan de 20");
    expect(tarjeta("Empanada de carne").textContent).toContain("Tocá para cargar");
  });

  it("agrupa en Pizzas y Empanadas, sin leyendas de más ni botón para volver", () => {
    tablero([muzza, carne]);

    expect(screen.getByRole("heading", { name: "Pizzas" })).toBeTruthy();
    expect(screen.getByRole("heading", { name: "Empanadas" })).toBeTruthy();
    expect(screen.queryByText(/una por relleno/)).toBeNull();
    expect(screen.queryByText(/Volver al panel/)).toBeNull();
  });

  it("resume cuánto queda de cada tipo", () => {
    tablero([muzza, napo, carne]);

    expect(screen.getByText("Pizzas que quedan").nextSibling?.textContent).toBe("24 de 30");
    expect(screen.getByText("Empanadas que quedan").nextSibling?.textContent).toBe("—");
  });

  it("avisa cuando un producto se agotó o queda poco", () => {
    tablero([item(1, "Muzzarella", "PIZZA", 20, 0), item(2, "Napolitana", "PIZZA", 20, 3)]);

    expect(tarjeta("Muzzarella").textContent).toContain("Agotado");
    expect(tarjeta("Napolitana").textContent).toContain("Queda poco");
  });

  it("sin productos explica cómo empezar", () => {
    tablero([]);

    expect(screen.getByText(/Todavía no hay productos/)).toBeTruthy();
  });
});

describe("TableroStock: nada cargado todavía", () => {
  const vacio = [item(1, "Muzzarella", "PIZZA", 0), item(3, "Empanada de carne", "EMPANADA", 0)];

  it("invita a copiar el día anterior", () => {
    tablero(vacio);

    expect(screen.getByText("Todavía no cargaste el stock de hoy")).toBeTruthy();
    expect(screen.getByRole("button", { name: "Copiar el de ayer" })).toBeTruthy();
  });

  it("copiar el de ayer llena el tablero con lo que devuelve el backend", async () => {
    vi.mocked(copiarStockDeAyer).mockResolvedValue([item(1, "Muzzarella", "PIZZA", 20), item(3, "Empanada de carne", "EMPANADA", 48)]);
    tablero(vacio);

    fireEvent.click(screen.getByRole("button", { name: "Copiar el de ayer" }));

    expect(await screen.findByText(/se copió el stock del último día cargado/)).toBeTruthy();
    expect(tarjeta("Empanada de carne").textContent).toContain("48");
    expect(screen.queryByText("Todavía no cargaste el stock de hoy")).toBeNull();
  });

  it("si no hay un día anterior muestra el motivo del backend", async () => {
    vi.mocked(copiarStockDeAyer).mockRejectedValue(new ErrorValidacion({ general: "No hay stock de días anteriores para copiar" }));
    tablero(vacio);

    fireEvent.click(screen.getByRole("button", { name: "Copiar el de ayer" }));

    expect(await screen.findByText("No hay stock de días anteriores para copiar")).toBeTruthy();
  });
});

describe("TableroStock: copiar el de ayer con stock ya cargado", () => {
  it("pide confirmación antes de reemplazar lo cargado", async () => {
    vi.mocked(copiarStockDeAyer).mockResolvedValue([muzza]);
    tablero([muzza, napo]);

    fireEvent.click(screen.getByRole("button", { name: "Copiar el de ayer" }));
    expect(copiarStockDeAyer).not.toHaveBeenCalled();
    expect(screen.getByText(/reemplaza lo que cargaste hoy/)).toBeTruthy();

    fireEvent.click(screen.getByRole("button", { name: "Sí, copiar" }));

    await waitFor(() => expect(copiarStockDeAyer).toHaveBeenCalled());
  });

  it("se puede arrepentir", () => {
    tablero([muzza]);

    fireEvent.click(screen.getByRole("button", { name: "Copiar el de ayer" }));
    fireEvent.click(screen.getByRole("button", { name: "No" }));

    expect(copiarStockDeAyer).not.toHaveBeenCalled();
    expect(screen.queryByText(/reemplaza lo que cargaste hoy/)).toBeNull();
  });
});

describe("TableroStock: el panel de un producto", () => {
  it("tocar una tarjeta abre el panel con la cantidad actual y atajos según el tipo", () => {
    tablero([muzza, carne]);

    fireEvent.click(tarjeta("Muzzarella"));

    expect(within(panel()).getByRole("heading", { name: "Muzzarella" })).toBeTruthy();
    expect((within(panel()).getByLabelText("Cantidad de Muzzarella") as HTMLInputElement).value).toBe("20");
    expect(within(panel()).getByRole("button", { name: "Sumar 5 a Muzzarella" })).toBeTruthy();
    expect(within(panel()).getByText(/Ya se vendieron 6/)).toBeTruthy();
  });

  it("las empanadas se cargan de a media docena, una docena y dos docenas", () => {
    tablero([carne]);

    fireEvent.click(tarjeta("Empanada de carne"));
    fireEvent.click(within(panel()).getByRole("button", { name: "Sumar 12 a Empanada de carne" }));

    expect((within(panel()).getByLabelText("Cantidad de Empanada de carne") as HTMLInputElement).value).toBe("12");
    expect(within(panel()).getByRole("button", { name: "Sumar 6 a Empanada de carne" })).toBeTruthy();
    expect(within(panel()).getByRole("button", { name: "Sumar 24 a Empanada de carne" })).toBeTruthy();
  });

  it("guarda solo ese producto, cierra el panel y la tarjeta se actualiza", async () => {
    vi.mocked(guardarStock).mockResolvedValue([item(1, "Muzzarella", "PIZZA", 30, 24), napo]);
    tablero([muzza, napo]);

    fireEvent.click(tarjeta("Muzzarella"));
    fireEvent.click(within(panel()).getByRole("button", { name: "Sumar 10 a Muzzarella" }));
    fireEvent.click(within(panel()).getByRole("button", { name: "Guardar" }));

    await waitFor(() => expect(guardarStock).toHaveBeenCalledWith([{ productoId: 1, cantidad: 30 }]));
    await waitFor(() => expect(screen.queryByRole("dialog")).toBeNull());
    expect(tarjeta("Muzzarella").textContent).toContain("24");
  });

  it("no deja cargar menos de lo que ya se vendió", () => {
    tablero([muzza]);

    fireEvent.click(tarjeta("Muzzarella"));
    fireEvent.change(within(panel()).getByLabelText("Cantidad de Muzzarella"), { target: { value: "2" } });

    expect((within(panel()).getByLabelText("Cantidad de Muzzarella") as HTMLInputElement).value).toBe("6");
  });

  it("dice cuántas van a quedar con la cantidad elegida", () => {
    tablero([muzza]);

    fireEvent.click(tarjeta("Muzzarella"));
    fireEvent.click(within(panel()).getByRole("button", { name: "Sumar 10 a Muzzarella" }));

    expect(within(panel()).getByText(/van a quedar/).textContent).toContain("24");
  });

  it("Guardar y seguir guarda y pasa al próximo producto sin cerrar el panel", async () => {
    vi.mocked(guardarStock).mockResolvedValue([item(1, "Muzzarella", "PIZZA", 20, 14), napo]);
    tablero([muzza, napo]);

    fireEvent.click(tarjeta("Muzzarella"));
    fireEvent.click(within(panel()).getByRole("button", { name: "Guardar y seguir con Napolitana" }));

    await waitFor(() => expect(within(panel()).getByRole("heading", { name: "Napolitana" })).toBeTruthy());
    expect(guardarStock).toHaveBeenCalledWith([{ productoId: 1, cantidad: 20 }]);
    expect((within(panel()).getByLabelText("Cantidad de Napolitana") as HTMLInputElement).value).toBe("10");
  });

  it("el último producto no ofrece seguir", () => {
    tablero([muzza, napo]);

    fireEvent.click(tarjeta("Napolitana"));

    expect(within(panel()).queryByRole("button", { name: /Guardar y seguir/ })).toBeNull();
  });

  it("Marcar agotado deja lo cargado igual a lo vendido para que el contador llegue a cero", async () => {
    vi.mocked(guardarStock).mockResolvedValue([item(1, "Muzzarella", "PIZZA", 6, 0), napo]);
    tablero([muzza, napo]);

    fireEvent.click(tarjeta("Muzzarella"));
    fireEvent.click(within(panel()).getByRole("button", { name: "Marcar agotado" }));

    await waitFor(() => expect(guardarStock).toHaveBeenCalledWith([{ productoId: 1, cantidad: 6 }]));
    await waitFor(() => expect(screen.queryByRole("dialog")).toBeNull());
    expect(tarjeta("Muzzarella").textContent).toContain("Agotado");
  });

  it("si no queda nada para vender no ofrece marcar agotado", () => {
    tablero([item(1, "Muzzarella", "PIZZA", 20, 0)]);

    fireEvent.click(tarjeta("Muzzarella"));

    expect(within(panel()).queryByRole("button", { name: "Marcar agotado" })).toBeNull();
  });

  it("si el backend rechaza el guardado, el panel sigue abierto y muestra el motivo", async () => {
    vi.mocked(guardarStock).mockRejectedValue(new ErrorValidacion({ general: "La cantidad no puede superar las 10000 unidades" }));
    tablero([muzza]);

    fireEvent.click(tarjeta("Muzzarella"));
    fireEvent.click(within(panel()).getByRole("button", { name: "Guardar" }));

    expect(await within(panel()).findByText("La cantidad no puede superar las 10000 unidades")).toBeTruthy();
    expect(screen.queryByRole("dialog")).toBeTruthy();
  });

  it("una tarjeta sin cargar abre el panel en cero y ofrece cargarla", () => {
    tablero([carne]);

    fireEvent.click(tarjeta("Empanada de carne"));

    expect(within(panel()).getByText("Todavía no cargaste este producto hoy")).toBeTruthy();
    expect((within(panel()).getByLabelText("Cantidad de Empanada de carne") as HTMLInputElement).value).toBe("0");
    expect(within(panel()).queryByRole("button", { name: "Marcar agotado" })).toBeNull();
  });
});
