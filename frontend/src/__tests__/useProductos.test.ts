import { act, renderHook } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";
import { useProductos } from "@/hooks/useProductos";
import * as api from "@/services/api";
import type { Producto } from "@/types/producto";

const muzza: Producto = { id: 1, nombre: "Muzzarella", precio: 9000, tipo: "PIZZA" };
const carne: Producto = { id: 2, nombre: "Empanada de carne", precio: 1800, tipo: "EMPANADA" };

async function conLista() {
  vi.spyOn(api, "getProductos").mockResolvedValue([muzza, carne]);
  const hook = renderHook(() => useProductos());
  await act(() => hook.result.current.alternarLista());
  return hook;
}

describe("useProductos", () => {
  it("empieza con la lista oculta y vacía", () => {
    const { result } = renderHook(() => useProductos());
    expect(result.current.estado).toBe("oculta");
    expect(result.current.productos).toEqual([]);
  });

  it("carga la lista al alternar", async () => {
    const { result } = await conLista();
    expect(result.current.estado).toBe("visible");
    expect(result.current.productos).toEqual([muzza, carne]);
  });

  it("pasa por 'cargando' mientras espera al backend", async () => {
    let resolver!: (p: Producto[]) => void;
    vi.spyOn(api, "getProductos").mockReturnValue(new Promise((r) => (resolver = r)));
    const { result } = renderHook(() => useProductos());

    let promesa!: Promise<void>;
    act(() => {
      promesa = result.current.alternarLista();
    });
    expect(result.current.estado).toBe("cargando");

    await act(async () => {
      resolver([muzza]);
      await promesa;
    });
    expect(result.current.estado).toBe("visible");
  });

  it("pasa a 'error' si falla la carga", async () => {
    vi.spyOn(api, "getProductos").mockRejectedValue(new Error("caído"));
    const { result } = renderHook(() => useProductos());
    await act(() => result.current.alternarLista());
    expect(result.current.estado).toBe("error");
  });

  it("oculta la lista al alternar de nuevo, sin volver a pedirla", async () => {
    const { result } = await conLista();
    await act(() => result.current.alternarLista());
    expect(result.current.estado).toBe("oculta");
    expect(api.getProductos).toHaveBeenCalledTimes(1);
  });

  it("agrega un producto solo si la lista está visible", async () => {
    const nuevo: Producto = { id: 3, nombre: "Fugazzeta", precio: 9500, tipo: "PIZZA" };

    const oculta = renderHook(() => useProductos());
    act(() => oculta.result.current.agregar(nuevo));
    expect(oculta.result.current.productos).toEqual([]);

    const { result } = await conLista();
    act(() => result.current.agregar(nuevo));
    expect(result.current.productos).toEqual([muzza, carne, nuevo]);
  });

  it("reemplaza un producto por id", async () => {
    const { result } = await conLista();
    const editado = { ...muzza, precio: 9900 };
    act(() => result.current.reemplazar(editado));
    expect(result.current.productos).toEqual([editado, carne]);
  });

  it("elimina un producto y devuelve true", async () => {
    vi.spyOn(api, "eliminarProducto").mockResolvedValue();
    const { result } = await conLista();

    let ok!: boolean;
    await act(async () => {
      ok = await result.current.eliminar(1);
    });

    expect(ok).toBe(true);
    expect(api.eliminarProducto).toHaveBeenCalledWith(1);
    expect(result.current.productos).toEqual([carne]);
    expect(result.current.errorBorrado).toBe("");
  });

  it("si falla el borrado conserva el producto, guarda el error y devuelve false", async () => {
    vi.spyOn(api, "eliminarProducto").mockRejectedValue(new Error("500"));
    const { result } = await conLista();

    let ok!: boolean;
    await act(async () => {
      ok = await result.current.eliminar(1);
    });

    expect(ok).toBe(false);
    expect(result.current.productos).toEqual([muzza, carne]);
    expect(result.current.errorBorrado).toMatch(/no se pudo eliminar/i);
  });

  it("limpia el error de borrado al reintentar", async () => {
    vi.spyOn(api, "eliminarProducto").mockRejectedValueOnce(new Error("500")).mockResolvedValueOnce();
    const { result } = await conLista();

    await act(async () => {
      await result.current.eliminar(1);
    });
    await act(async () => {
      await result.current.eliminar(1);
    });

    expect(result.current.errorBorrado).toBe("");
  });
});
