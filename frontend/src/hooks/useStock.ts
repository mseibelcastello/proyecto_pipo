"use client";

import { useState } from "react";
import { copiarStockDeAyer, ErrorValidacion, guardarStock } from "@/services/api";
import type { StockItem } from "@/types/stock";

export type MensajeStock = { variante: "ok" | "error"; texto: string };

// El stock de hoy tal como lo ve la pantalla. Cada producto se guarda por separado: no hay un "guardar todo".
export function useStock(inicial: StockItem[]) {
  const [items, setItems] = useState(inicial);
  const [ocupado, setOcupado] = useState(false);
  const [mensaje, setMensaje] = useState<MensajeStock | null>(null);

  // Ejecuta una operación sobre el stock. Devuelve true si salió bien; si no, deja el motivo en "mensaje".
  async function ejecutar(operacion: () => Promise<StockItem[]>, textoOk?: string): Promise<boolean> {
    setOcupado(true);
    setMensaje(null);
    try {
      setItems(await operacion());
      if (textoOk) {
        setMensaje({ variante: "ok", texto: textoOk });
      }
      return true;
    } catch (error) {
      const motivo = error instanceof ErrorValidacion ? Object.values(error.errores)[0] : null;
      setMensaje({
        variante: "error",
        texto: motivo ?? "No se pudo completar la operación. ¿Está corriendo el backend?",
      });
      return false;
    } finally {
      setOcupado(false);
    }
  }

  // Fija cuántas unidades se cargaron hoy de un producto (lo ya vendido se conserva).
  function cargar(productoId: number, cantidad: number, textoOk?: string) {
    return ejecutar(() => guardarStock([{ productoId, cantidad }]), textoOk);
  }

  function copiarAyer() {
    return ejecutar(copiarStockDeAyer, "Listo: se copió el stock del último día cargado. Ajustá lo que haga falta.");
  }

  function limpiarMensaje() {
    setMensaje(null);
  }

  return { items, ocupado, mensaje, cargar, copiarAyer, limpiarMensaje };
}
