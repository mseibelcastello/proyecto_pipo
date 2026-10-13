"use client";

import { useState } from "react";
import { eliminarProducto, getProductos } from "@/services/api";
import type { Producto } from "@/types/producto";

export type EstadoLista = "oculta" | "cargando" | "visible" | "error";

// Guarda la lista de productos y las operaciones sobre ella, para que los componentes
// solo se ocupen de mostrarla.
export function useProductos() {
  const [estado, setEstado] = useState<EstadoLista>("oculta");
  const [productos, setProductos] = useState<Producto[]>([]);
  const [errorBorrado, setErrorBorrado] = useState("");

  async function alternarLista() {
    if (estado === "visible") {
      setEstado("oculta");
      return;
    }

    setEstado("cargando");
    try {
      setProductos(await getProductos());
      setEstado("visible");
    } catch {
      setEstado("error");
    }
  }

  // Si la lista está visible, el producto nuevo se agrega sin volver a pedirla.
  // Si está oculta, se vuelve a pedir completa cuando se muestre.
  function agregar(producto: Producto) {
    if (estado === "visible") {
      setProductos((actuales) => [...actuales, producto]);
    }
  }

  function reemplazar(producto: Producto) {
    setProductos((actuales) => actuales.map((p) => (p.id === producto.id ? producto : p)));
  }

  // Devuelve true si se pudo eliminar.
  async function eliminar(id: number): Promise<boolean> {
    setErrorBorrado("");
    try {
      await eliminarProducto(id);
      setProductos((actuales) => actuales.filter((p) => p.id !== id));
      return true;
    } catch {
      setErrorBorrado("No se pudo eliminar el producto. Probá de nuevo.");
      return false;
    }
  }

  return { estado, productos, errorBorrado, alternarLista, agregar, reemplazar, eliminar };
}
