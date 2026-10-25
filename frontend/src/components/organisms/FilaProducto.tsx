import ChipTipo from "@/components/molecules/ChipTipo";
import { formatearPrecio } from "@/lib/formato";
import styles from "@/styles/organisms/FilaProducto.module.css";
import type { Producto } from "@/types/producto";

type Props = {
  producto: Producto;
  activa: boolean; // es el producto que está abierto en el panel lateral
  onElegir: () => void;
};

// Un producto como recuadro tocable: nombre, tipo y precio. Al tocarlo se abre su panel (PanelDeProducto).
export default function FilaProducto({ producto, activa, onElegir }: Props) {
  return (
    <li className={styles.fila}>
      <button
        type="button"
        className={`${styles.cabecera}${activa ? ` ${styles.activa}` : ""}`}
        onClick={onElegir}
        aria-haspopup="dialog"
      >
        <span className={styles.nombre}>{producto.nombre}</span>
        <ChipTipo tipo={producto.tipo} />
        <span className={styles.precio}>{formatearPrecio(producto.precio)}</span>
        <span className={styles.flecha} aria-hidden="true">
          ›
        </span>
      </button>
    </li>
  );
}
