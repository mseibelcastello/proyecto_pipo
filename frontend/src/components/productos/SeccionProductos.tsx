"use client";

import { useState } from "react";
import { useProductos } from "@/hooks/useProductos";
import type { Producto } from "@/types/producto";
import TarjetaFormulario from "./TarjetaFormulario";
import TarjetaLista from "./TarjetaLista";

// Une el formulario y la lista: comparten los productos y qué producto se está editando.
export default function SeccionProductos() {
  const { estado, productos, errorBorrado, alternarLista, agregar, reemplazar, eliminar } =
    useProductos();
  const [editando, setEditando] = useState<Producto | null>(null);

  function alternar() {
    if (estado === "visible") {
      setEditando(null); // al ocultar la lista se cancela la edición
    }
    alternarLista();
  }

  function editado(producto: Producto) {
    reemplazar(producto);
    setEditando(null);
  }

  async function eliminarProducto(id: number) {
    const eliminado = await eliminar(id);
    if (eliminado && editando?.id === id) {
      setEditando(null);
    }
    return eliminado;
  }

  return (
    <div className="row">
      <div className="col s12 l4">
        <TarjetaFormulario
          editando={editando}
          onCreado={agregar}
          onEditado={editado}
          onCancelarEdicion={() => setEditando(null)}
        />
      </div>
      <div className="col s12 l8">
        <TarjetaLista
          estado={estado}
          productos={productos}
          errorBorrado={errorBorrado}
          editandoId={editando?.id}
          onAlternar={alternar}
          onEditar={setEditando}
          onEliminar={eliminarProducto}
        />
      </div>
    </div>
  );
}
