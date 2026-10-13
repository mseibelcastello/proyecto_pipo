import { TIPOS } from "@/lib/tipos";
import styles from "@/styles/productos/ChipTipo.module.css";
import type { TipoProducto } from "@/types/producto";

export default function ChipTipo({ tipo }: { tipo: TipoProducto }) {
  return <span className={`${styles.chip} ${styles[tipo]}`}>{TIPOS[tipo].etiqueta}</span>;
}
