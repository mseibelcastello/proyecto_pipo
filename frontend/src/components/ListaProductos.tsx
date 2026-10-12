import { getProductos } from "@/services/api";
import type { Producto } from "@/types/producto";
import styles from "./ListaProductos.module.css";

const formatoPrecio = new Intl.NumberFormat("es-AR", {
  style: "currency",
  currency: "ARS",
  maximumFractionDigits: 0,
});

export default async function ListaProductos() {
  let productos: Producto[] | null = null;

  try {
    productos = await getProductos();
  } catch {
    // El backend está apagado o respondió con error.
  }

  if (!productos) {
    return <p>No se pudieron cargar los productos.</p>;
  }

  if (productos.length === 0) {
    return <p>Todavía no hay productos cargados.</p>;
  }

  return (
    <table className={styles.tabla}>
      <thead>
        <tr>
          <th>Nombre</th>
          <th>Tipo</th>
          <th className={styles.precio}>Precio</th>
        </tr>
      </thead>
      <tbody>
        {productos.map((producto) => (
          <tr key={producto.id}>
            <td>{producto.nombre}</td>
            <td>{producto.tipo === "PIZZA" ? "Pizza" : "Empanada"}</td>
            <td className={styles.precio}>{formatoPrecio.format(producto.precio)}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
