"use client";

import { useEffect, useState } from "react";
import { copiarStockDeAyer, ErrorValidacion, getStock, guardarStock } from "@/services/api";
import type { StockItem } from "@/types/stock";

export type EstadoStock = "cargando" | "listo" | "error";
export type MensajeStock = { variante: "ok" | "error"; texto: string };

const MAXIMO = 10000; // el mismo límite que valida el backend

function aCantidades(lista: StockItem[]): Record<number, number> {
  return Object.fromEntries(lista.map((item) => [item.productoId, item.cantidadInicial]));
}

// Guarda el stock de hoy y las cantidades que se están editando en pantalla.
export function useStock() {
  const [estado, setEstado] = useState<EstadoStock>("cargando");
  const [items, setItems] = useState<StockItem[]>([]);
  const [cantidades, setCantidades] = useState<Record<number, number>>({});
  const [ocupado, setOcupado] = useState(false);
  const [mensaje, setMensaje] = useState<MensajeStock | null>(null);
  const [fecha, setFecha] = useState(""); // el día del stock, se completa al cargarlo

  useEffect(() => {
    getStock()
      .then((lista) => {
        setItems(lista);
        setCantidades(aCantidades(lista));
        setFecha(new Intl.DateTimeFormat("es-AR", { dateStyle: "full" }).format(new Date()));
        setEstado("listo");
      })
      .catch(() => setEstado("error"));
  }, []);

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

  return { estado, fecha, items, cantidades, ocupado, mensaje, cambiar, guardar, copiarAyer };
}
