import ProductoResumen from "@/components/molecules/ProductoResumen";
import styles from "@/styles/molecules/FilaProducto.module.css";
import type { Producto } from "@/types/producto";

type Props = {
  producto: Producto;
  activa: boolean; // es el producto que está abierto en el panel lateral
  onElegir: () => void;
};

// Un producto como recuadro tocable. Al tocarlo se abre su panel (PanelDeProducto).
export default function FilaProducto({ producto, activa, onElegir }: Props) {
  return (
    <li className={styles.fila}>
      <button
        type="button"
        className={`${styles.cabecera}${activa ? ` ${styles.activa}` : ""}`}
        onClick={onElegir}
        aria-haspopup="dialog"
      >
        <ProductoResumen producto={producto} destacado />
        <span className={styles.flecha} aria-hidden="true">
          ›
        </span>
      </button>
    </li>
  );
}
