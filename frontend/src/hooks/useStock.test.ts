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

beforeEach(() => vi.clearAllMocks());

describe("useStock", () => {
  it("parte del stock que trajo el servidor", () => {
    const { result } = renderHook(() => useStock([item(1, 20), item(2, 0)]));

    expect(result.current.items).toHaveLength(2);
    expect(result.current.mensaje).toBeNull();
  });

  it("cargar guarda solo ese producto y se queda con la lista que devuelve el backend", async () => {
    vi.mocked(guardarStock).mockResolvedValue([item(1, 30), item(2, 0)]);
    const { result } = renderHook(() => useStock([item(1, 20), item(2, 0)]));

    let salioBien = false;
    await act(async () => {
      salioBien = await result.current.cargar(1, 30, "Guardado");
    });

    expect(guardarStock).toHaveBeenCalledWith([{ productoId: 1, cantidad: 30 }]);
    expect(salioBien).toBe(true);
    expect(result.current.items[0].cantidadInicial).toBe(30);
    expect(result.current.mensaje).toEqual({ variante: "ok", texto: "Guardado" });
    expect(result.current.ocupado).toBe(false);
  });

  it("cargar sin texto de éxito no deja ningún mensaje", async () => {
    vi.mocked(guardarStock).mockResolvedValue([item(1, 30)]);
    const { result } = renderHook(() => useStock([item(1, 20)]));

    await act(async () => {
      await result.current.cargar(1, 30);
    });

    expect(result.current.mensaje).toBeNull();
  });

  it("si el backend rechaza el cambio, devuelve false y muestra su motivo sin tocar el stock", async () => {
    vi.mocked(guardarStock).mockRejectedValue(new ErrorValidacion({ general: "Ya se vendieron 15" }));
    const { result } = renderHook(() => useStock([item(1, 20)]));

    let salioBien = true;
    await act(async () => {
      salioBien = await result.current.cargar(1, 10);
    });

    expect(salioBien).toBe(false);
    expect(result.current.mensaje).toEqual({ variante: "error", texto: "Ya se vendieron 15" });
    expect(result.current.items[0].cantidadInicial).toBe(20);
  });

  it("si el backend no responde, avisa con un mensaje general", async () => {
    vi.mocked(copiarStockDeAyer).mockRejectedValue(new TypeError("fetch failed"));
    const { result } = renderHook(() => useStock([item(1, 20)]));

    await act(async () => {
      await result.current.copiarAyer();
    });

    expect(result.current.mensaje?.variante).toBe("error");
    expect(result.current.mensaje?.texto).toContain("¿Está corriendo el backend?");
  });

  it("copiar el de ayer reemplaza todo por lo que devuelve el backend", async () => {
    vi.mocked(copiarStockDeAyer).mockResolvedValue([item(1, 12), item(2, 8)]);
    const { result } = renderHook(() => useStock([item(1, 0), item(2, 0)]));

    await act(async () => {
      await result.current.copiarAyer();
    });

    expect(result.current.items.map((i) => i.cantidadInicial)).toEqual([12, 8]);
    expect(result.current.mensaje?.variante).toBe("ok");
  });

  it("limpiarMensaje saca el aviso", async () => {
    vi.mocked(copiarStockDeAyer).mockResolvedValue([item(1, 12)]);
    const { result } = renderHook(() => useStock([item(1, 0)]));
    await act(async () => {
      await result.current.copiarAyer();
    });

    act(() => result.current.limpiarMensaje());

    expect(result.current.mensaje).toBeNull();
  });
});
