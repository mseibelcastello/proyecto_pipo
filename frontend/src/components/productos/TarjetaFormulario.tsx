"use client";

import Tarjeta from "@/components/ui/Tarjeta";
import type { Producto } from "@/types/producto";
import FormularioProducto from "./FormularioProducto";

type Props = {
  editando: Producto | null;
  onCreado: (producto: Producto) => void;
  onEditado: (producto: Producto) => void;
  onCancelarEdicion: () => void;
};

// Muestra el formulario de alta, o el de edición si hay un producto seleccionado.
export default function TarjetaFormulario({ editando, onCreado, onEditado, onCancelarEdicion }: Props) {
  if (editando) {
    return (
      <Tarjeta titulo="Editar producto" subtitulo={editando.nombre} destacada>
        {/* key: al cambiar de producto el formulario se reinicia con sus datos */}
        <FormularioProducto
          key={editando.id}
          producto={editando}
          onGuardado={onEditado}
          onCancelar={onCancelarEdicion}
        />
      </Tarjeta>
    );
  }

  return (
    <Tarjeta titulo="Nuevo producto">
      <FormularioProducto key="nuevo" onGuardado={onCreado} />
    </Tarjeta>
  );
}
