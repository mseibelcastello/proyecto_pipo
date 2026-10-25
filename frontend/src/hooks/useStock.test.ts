import { act, renderHook } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { copiarStockDeAyer, ErrorValidacion, guardarStock } from "@/services/api";
import type { StockItem } from "@/types/stock";
import { useStock } from "./useStock";

vi.mock("@/services/api", async (importar) => ({
  ...(await importar<typeof import("@/services/api")>()),
  guardarStock: vi.fn(),
  copiarStockDeAyer: vi.fn(),
}));

const item = (productoId: number, cantidadInicial: number): StockItem => ({
  productoId,
  nombre: `Producto ${productoId}`,
  tipo: "PIZZA",
  fecha: "2026-10-24",
  cantidadInicial,
  cantidadDisponible: cantidadInicial,
});

beforeEach(() => {
  vi.clearAllMocks();
});

describe("useStock", () => {
  it("parte de las cantidades que trajo el servidor", () => {
    const { result } = renderHook(() => useStock([item(1, 20), item(2, 0)]));

    expect(result.current.cantidades).toEqual({ 1: 20, 2: 0 });
  });

  it.each([
    [-5, 0],
    [3.9, 3],
    [10001, 10000],
    [Number.NaN, 0],
  ])("al cambiar a %s queda en %s", (ingresado, esperado) => {
    const { result } = renderHook(() => useStock([item(1, 20)]));

    act(() => result.current.cambiar(1, ingresado));

    expect(result.current.cantidades[1]).toBe(esperado);
  });

  it("guarda las cantidades editadas y muestra el resultado", async () => {
    vi.mocked(guardarStock).mockResolvedValue([item(1, 30)]);
    const { result } = renderHook(() => useStock([item(1, 20)]));

    act(() => result.current.cambiar(1, 30));
    await act(() => result.current.guardar());

    expect(guardarStock).toHaveBeenCalledWith([{ productoId: 1, cantidad: 30 }]);
    expect(result.current.mensaje).toEqual({ variante: "ok", texto: "Stock de hoy guardado" });
    expect(result.current.ocupado).toBe(false);
  });

  it("muestra el motivo que da el backend cuando rechaza el guardado", async () => {
    vi.mocked(guardarStock).mockRejectedValue(new ErrorValidacion({ general: "Ya se vendieron 15" }));
    const { result } = renderHook(() => useStock([item(1, 20)]));

    await act(() => result.current.guardar());

    expect(result.current.mensaje).toEqual({ variante: "error", texto: "Ya se vendieron 15" });
  });

  it("si el backend no responde, avisa con un mensaje general", async () => {
    vi.mocked(copiarStockDeAyer).mockRejectedValue(new TypeError("fetch failed"));
    const { result } = renderHook(() => useStock([item(1, 20)]));

    await act(() => result.current.copiarAyer());

    expect(result.current.mensaje?.variante).toBe("error");
    expect(result.current.mensaje?.texto).toContain("¿Está corriendo el backend?");
  });

  it("copiar el de ayer reemplaza las cantidades por las que devuelve el backend", async () => {
    vi.mocked(copiarStockDeAyer).mockResolvedValue([item(1, 12)]);
    const { result } = renderHook(() => useStock([item(1, 0)]));

    await act(() => result.current.copiarAyer());

    expect(result.current.cantidades).toEqual({ 1: 12 });
  });
});

describe("useStock: cambios sin guardar", () => {
  it("al principio no hay cambios", () => {
    const { result } = renderHook(() => useStock([item(1, 20), item(2, 0)]));

    expect(result.current.hayCambios).toBe(false);
  });

  it("tocar una cantidad marca que hay cambios, y volver al valor original los quita", () => {
    const { result } = renderHook(() => useStock([item(1, 20)]));

    act(() => result.current.cambiar(1, 25));
    expect(result.current.hayCambios).toBe(true);

    act(() => result.current.cambiar(1, 20));
    expect(result.current.hayCambios).toBe(false);
  });

  it("después de guardar ya no hay cambios", async () => {
    vi.mocked(guardarStock).mockResolvedValue([item(1, 30)]);
    const { result } = renderHook(() => useStock([item(1, 20)]));

    act(() => result.current.cambiar(1, 30));
    await act(() => result.current.guardar());

    expect(result.current.hayCambios).toBe(false);
  });
});
