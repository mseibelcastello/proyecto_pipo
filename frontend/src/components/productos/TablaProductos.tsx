import type { Producto } from "@/types/producto";
import FilaProducto from "./FilaProducto";

type Props = {
  productos: Producto[];
  editandoId?: number;
  onEditar: (producto: Producto) => void;
  onEliminar: (id: number) => Promise<boolean>;
};

export default function TablaProductos({ productos, editandoId, onEditar, onEliminar }: Props) {
  return (
    <div className="tabla-contenedor">
      <table className="tabla">
        <thead>
          <tr>
            <th>Nombre</th>
            <th>Tipo</th>
            <th className="precio">Precio</th>
            <th>Acciones</th>
          </tr>
        </thead>
        <tbody>
          {productos.map((producto) => (
            <FilaProducto
              key={producto.id}
              producto={producto}
              editando={producto.id === editandoId}
              onEditar={onEditar}
              onEliminar={onEliminar}
            />
          ))}
        </tbody>
      </table>
    </div>
  );
}
