"use client";

import { useState } from "react";
import Boton from "@/components/atoms/Boton";
import { formatearPrecio } from "@/lib/formato";
import styles from "@/styles/molecules/FilaProducto.module.css";
import type { Producto } from "@/types/producto";
import ChipTipo from "./ChipTipo";

type Props = {
  producto: Producto;
  editando: boolean;
  onEditar: (producto: Producto) => void;
  onEliminar: (id: number) => Promise<boolean>;
};

// Una fila de la tabla de productos. En celulares cada fila se convierte en una tarjeta.
export default function FilaProducto({ producto, editando, onEditar, onEliminar }: Props) {
  const [confirmando, setConfirmando] = useState(false);

  async function confirmarEliminar() {
    await onEliminar(producto.id);
    setConfirmando(false);
  }

  return (
    <tr className={`${styles.fila}${editando ? ` ${styles.editando}` : ""}`}>
      <td className={`${styles.celda} ${styles.nombre}`}>{producto.nombre}</td>
      <td className={styles.celda} data-etiqueta="Tipo">
        <ChipTipo tipo={producto.tipo} />
      </td>
      <td className={`${styles.celda} ${styles.precio}`} data-etiqueta="Precio">
        {formatearPrecio(producto.precio)}
      </td>
      <td className={`${styles.celda} ${styles.acciones}`}>
        {confirmando ? (
          <span className={styles.confirmar}>
            <span>¿Eliminar?</span>
            <Boton variante="peligro" chico onClick={confirmarEliminar}>
              Sí, eliminar
            </Boton>
            <Boton variante="secundario" chico onClick={() => setConfirmando(false)}>
              No
            </Boton>
          </span>
        ) : (
          <>
            <Boton
              variante="secundario"
              chico
              onClick={() => onEditar(producto)}
              aria-label={`Editar ${producto.nombre}`}
            >
              Editar
            </Boton>
            <Boton
              variante="secundario"
              chico
              onClick={() => setConfirmando(true)}
              aria-label={`Eliminar ${producto.nombre}`}
            >
              Eliminar
            </Boton>
          </>
        )}
      </td>
    </tr>
  );
}
