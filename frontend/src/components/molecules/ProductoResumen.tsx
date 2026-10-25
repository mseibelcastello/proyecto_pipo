import ChipTipo from "@/components/molecules/ChipTipo";
import { formatearPrecio } from "@/lib/formato";
import styles from "@/styles/molecules/ProductoResumen.module.css";
import type { Producto } from "@/types/producto";

type Props = {
  producto: Producto;
  destacado?: boolean; // nombre más grande, para cuando el resumen es todo un recuadro tocable
};

// Nombre, tipo y precio de un producto. Celular: el nombre en su línea y debajo el tipo y el precio.
export default function ProductoResumen({ producto, destacado = false }: Props) {
  return (
    <span className={`${styles.resumen}${destacado ? ` ${styles.destacado}` : ""}`}>
      <span className={styles.nombre}>{producto.nombre}</span>
      <ChipTipo tipo={producto.tipo} />
      <span className={styles.precio}>{formatearPrecio(producto.precio)}</span>
    </span>
  );
}
