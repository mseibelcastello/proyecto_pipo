import type { StockItem } from "@/types/stock";
import styles from "@/styles/molecules/FilaStock.module.css";
import Contador from "./Contador";

type Props = {
  item: StockItem;
  cantidad: number;
  onCambio: (productoId: number, cantidad: number) => void;
};

// Un producto con la cantidad que va a haber hoy. Si ya se cargó, muestra cuántas quedan.
export default function FilaStock({ item, cantidad, onCambio }: Props) {
  return (
    <li className={styles.fila}>
      <div className={styles.datos}>
        <span className={styles.nombre}>{item.nombre}</span>
        {item.cantidadInicial > 0 && (
          <span className={styles.quedan}>Quedan {item.cantidadDisponible}</span>
        )}
      </div>
      <Contador
        id={`stock-${item.productoId}`}
        etiqueta={item.nombre}
        valor={cantidad}
        onCambio={(valor) => onCambio(item.productoId, valor)}
        salto={10}
      />
    </li>
  );
}
