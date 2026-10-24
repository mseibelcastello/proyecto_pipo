import Link from "next/link";
import { formatearPrecio } from "@/lib/formato";
import styles from "@/styles/molecules/FilaProducto.module.css";
import type { Producto } from "@/types/producto";
import ChipTipo from "./ChipTipo";

type Props = {
  producto: Producto;
  href?: string; // si se pasa, la fila se puede tocar para ir a esa acción
};

// Un producto en la lista: nombre, tipo y precio.
export default function FilaProducto({ producto, href }: Props) {
  const contenido = (
    <>
      <span className={styles.nombre}>{producto.nombre}</span>
      <ChipTipo tipo={producto.tipo} />
      <span className={styles.precio}>{formatearPrecio(producto.precio)}</span>
      {href && (
        <span className={styles.flecha} aria-hidden="true">
          ›
        </span>
      )}
    </>
  );

  return (
    <li className={styles.item}>
      {href ? (
        <Link href={href} className={`${styles.fila} ${styles.tocable}`}>
          {contenido}
        </Link>
      ) : (
        <div className={styles.fila}>{contenido}</div>
      )}
    </li>
  );
}
