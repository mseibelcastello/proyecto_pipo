"use client";

import { useState } from "react";
import Tarjeta from "@/components/molecules/Tarjeta";
import { useProductos } from "@/hooks/useProductos";
import styles from "@/styles/organisms/SeccionProductos.module.css";
import type { Producto } from "@/types/producto";
import FormularioProducto from "./FormularioProducto";
import PanelListaProductos from "./PanelListaProductos";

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
    <div className={styles.seccion}>
      {editando ? (
        <Tarjeta titulo="Editar producto" subtitulo={editando.nombre} destacada>
          {/* key: al cambiar de producto el formulario se reinicia con sus datos */}
          <FormularioProducto
            key={editando.id}
            producto={editando}
            onGuardado={editado}
            onCancelar={() => setEditando(null)}
          />
        </Tarjeta>
      ) : (
        <Tarjeta titulo="Nuevo producto">
          <FormularioProducto key="nuevo" onGuardado={agregar} />
        </Tarjeta>
      )}

      <PanelListaProductos
        estado={estado}
        productos={productos}
        errorBorrado={errorBorrado}
        editandoId={editando?.id}
        onAlternar={alternar}
        onEditar={setEditando}
        onEliminar={eliminarProducto}
      />
    </div>
  );
}
