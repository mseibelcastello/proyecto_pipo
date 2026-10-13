"use client";

import Aviso from "@/components/ui/Aviso";
import BarraCarga from "@/components/ui/BarraCarga";
import Boton from "@/components/ui/Boton";
import Tarjeta from "@/components/ui/Tarjeta";
import Vacio from "@/components/ui/Vacio";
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

export default function TarjetaLista({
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
          {visible && <span className="contador">{productos.length}</span>}
        </>
      }
      acciones={
        <Boton
          variante="secundario"
          icono={visible ? "visibility_off" : "visibility"}
          onClick={onAlternar}
          disabled={estado === "cargando"}
        >
          {visible ? "Ocultar lista de productos" : "Ver lista de productos"}
        </Boton>
      }
    >
      {estado === "oculta" && (
        <Vacio>La lista está oculta. Tocá &ldquo;Ver lista de productos&rdquo; para cargarla.</Vacio>
      )}
      {estado === "cargando" && <BarraCarga descripcion="Cargando productos" />}
      {estado === "error" && (
        <Aviso variante="error">
          No se pudieron cargar los productos. Revisá que el backend esté corriendo e intentá de nuevo.
        </Aviso>
      )}
      {errorBorrado && <Aviso variante="error">{errorBorrado}</Aviso>}
      {visible && productos.length === 0 && (
        <Vacio>Todavía no hay productos. Agregá el primero desde el formulario.</Vacio>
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
