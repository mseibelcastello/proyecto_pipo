"use client";

import Aviso from "@/components/atoms/Aviso";
import BarraCarga from "@/components/atoms/BarraCarga";
import Boton from "@/components/atoms/Boton";
import Chip from "@/components/atoms/Chip";
import TextoVacio from "@/components/atoms/TextoVacio";
import Tarjeta from "@/components/molecules/Tarjeta";
import type { EstadoLista } from "@/hooks/useProductos";
import type { Producto } from "@/types/producto";
import TablaProductos from "./TablaProductos";

type Props = {
  estado: EstadoLista;
  productos: Producto[];
  errorBorrado: string;
  editandoId?: number;
  onAlternar: () => void;
  onEditar: (producto: Producto) => void;
  onEliminar: (id: number) => Promise<boolean>;
};

export default function PanelListaProductos({
  estado,
  productos,
  errorBorrado,
  editandoId,
  onAlternar,
  onEditar,
  onEliminar,
}: Props) {
  const visible = estado === "visible";

  return (
    <Tarjeta
      titulo={
        <>
          Productos
          {visible && <Chip variante="corteza">{productos.length}</Chip>}
        </>
      }
      acciones={
        <Boton variante="secundario" chico onClick={onAlternar} disabled={estado === "cargando"}>
          {visible ? "Ocultar lista de productos" : "Ver lista de productos"}
        </Boton>
      }
    >
      {estado === "oculta" && (
        <TextoVacio>La lista está oculta. Tocá &ldquo;Ver lista de productos&rdquo; para cargarla.</TextoVacio>
      )}
      {estado === "cargando" && <BarraCarga descripcion="Cargando productos" />}
      {estado === "error" && (
        <Aviso variante="error">
          No se pudieron cargar los productos. Revisá que el backend esté corriendo e intentá de nuevo.
        </Aviso>
      )}
      {errorBorrado && <Aviso variante="error">{errorBorrado}</Aviso>}
      {visible && productos.length === 0 && (
        <TextoVacio>Todavía no hay productos. Agregá el primero desde el formulario.</TextoVacio>
      )}
      {visible && productos.length > 0 && (
        <TablaProductos
          productos={productos}
          editandoId={editandoId}
          onEditar={onEditar}
          onEliminar={onEliminar}
        />
      )}
    </Tarjeta>
  );
}
