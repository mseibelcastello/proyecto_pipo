"use client";

import { useState } from "react";
import Boton from "@/components/ui/Boton";
import { formatearPrecio } from "@/lib/formato";
import type { Producto } from "@/types/producto";
import ChipTipo from "./ChipTipo";

type Props = {
  producto: Producto;
  editando: boolean;
  onEditar: (producto: Producto) => void;
  onEliminar: (id: number) => Promise<boolean>;
};

export default function FilaProducto({ producto, editando, onEditar, onEliminar }: Props) {
  const [confirmando, setConfirmando] = useState(false);

  async function confirmarEliminar() {
    await onEliminar(producto.id);
    setConfirmando(false);
  }

  return (
    <tr className={editando ? "fila-editando" : ""}>
      <td className="nombre">{producto.nombre}</td>
      <td>
        <ChipTipo tipo={producto.tipo} />
      </td>
      <td className="precio">{formatearPrecio(producto.precio)}</td>
      <td className="acciones">
        {confirmando ? (
          <span className="confirmar">
            ¿Eliminar?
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
              icono="edit"
              onClick={() => onEditar(producto)}
              aria-label={`Editar ${producto.nombre}`}
            >
              Editar
            </Boton>
            <Boton
              variante="secundario"
              chico
              icono="delete"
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
