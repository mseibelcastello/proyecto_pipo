import type { ReactNode } from "react";
import styles from "@/styles/atoms/Chip.module.css";

type Props = {
  variante?: "neutro" | "tomate" | "corteza";
  children: ReactNode;
};

// Etiqueta pequeña y redondeada, con color según la variante.
export default function Chip({ variante = "neutro", children }: Props) {
  return <span className={`${styles.chip} ${styles[variante]}`}>{children}</span>;
}
