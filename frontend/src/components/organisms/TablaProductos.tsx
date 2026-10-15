import FilaProducto from "@/components/molecules/FilaProducto";
import styles from "@/styles/organisms/TablaProductos.module.css";
import type { Producto } from "@/types/producto";

type Props = {
  productos: Producto[];
  editandoId?: number;
  onEditar: (producto: Producto) => void;
  onEliminar: (id: number) => Promise<boolean>;
};

// Los productos en una tabla. En celulares cada fila se muestra como una tarjeta (ver FilaProducto).
export default function TablaProductos({ productos, editandoId, onEditar, onEliminar }: Props) {
  return (
    <table className={styles.tabla}>
      <thead className={styles.encabezado}>
        <tr>
          <th className={styles.columna}>Nombre</th>
          <th className={styles.columna}>Tipo</th>
          <th className={`${styles.columna} ${styles.precio}`}>Precio</th>
          <th className={styles.columna}>Acciones</th>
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
  );
}
