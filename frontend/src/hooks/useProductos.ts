"use client";

import { useEffect, useState } from "react";
import { getProductos } from "@/services/api";
import type { Producto } from "@/types/producto";

export type EstadoLista = "cargando" | "listo" | "error";

// Carga los productos al abrir la pantalla.
export function useProductos() {
  const [estado, setEstado] = useState<EstadoLista>("cargando");
  const [productos, setProductos] = useState<Producto[]>([]);

  useEffect(() => {
    getProductos()
      .then((lista) => {
        setProductos(lista);
        setEstado("listo");
      })
      .catch(() => setEstado("error"));
  }, []);

  return { estado, productos };
}
