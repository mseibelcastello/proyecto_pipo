"use client";

import { useState } from "react";
import { copiarStockDeAyer, ErrorValidacion, guardarStock } from "@/services/api";
import type { StockItem } from "@/types/stock";

export type MensajeStock = { variante: "ok" | "error"; texto: string };

const MAXIMO = 10000; // el mismo límite que valida el backend

function aCantidades(lista: StockItem[]): Record<number, number> {
  return Object.fromEntries(lista.map((item) => [item.productoId, item.cantidadInicial]));
}

// Las cantidades que se están editando en pantalla, a partir del stock de hoy que trajo el servidor.
export function useStock(inicial: StockItem[]) {
  const [items, setItems] = useState(inicial);
  const [cantidades, setCantidades] = useState(() => aCantidades(inicial));
  const [ocupado, setOcupado] = useState(false);
  const [mensaje, setMensaje] = useState<MensajeStock | null>(null);

  // Hay cantidades editadas que todavía no se guardaron.
  const hayCambios = items.some((item) => (cantidades[item.productoId] ?? 0) !== item.cantidadInicial);

  function cambiar(productoId: number, cantidad: number) {
    const valida = Number.isFinite(cantidad) ? Math.min(Math.max(Math.trunc(cantidad), 0), MAXIMO) : 0;
    setCantidades((actuales) => ({ ...actuales, [productoId]: valida }));
    setMensaje(null);
  }

  // Ejecuta una operación sobre el stock y muestra el resultado en pantalla.
  async function ejecutar(operacion: () => Promise<StockItem[]>, textoOk: string) {
    setOcupado(true);
    setMensaje(null);
    try {
      const lista = await operacion();
      setItems(lista);
      setCantidades(aCantidades(lista));
      setMensaje({ variante: "ok", texto: textoOk });
    } catch (error) {
      const motivo = error instanceof ErrorValidacion ? Object.values(error.errores)[0] : null;
      setMensaje({
        variante: "error",
        texto: motivo ?? "No se pudo completar la operación. ¿Está corriendo el backend?",
      });
    } finally {
      setOcupado(false);
    }
  }

  function guardar() {
    const lista = items.map((item) => ({
      productoId: item.productoId,
      cantidad: cantidades[item.productoId] ?? 0,
    }));
    return ejecutar(() => guardarStock(lista), "Stock de hoy guardado");
  }

  function copiarAyer() {
    return ejecutar(copiarStockDeAyer, "Se copió el stock del último día cargado. Revisalo y guardalo si está bien.");
  }

  return { items, cantidades, hayCambios, ocupado, mensaje, cambiar, guardar, copiarAyer };
}
