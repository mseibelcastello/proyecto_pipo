import type { ReactNode } from "react";
import styles from "@/styles/atoms/TextoVacio.module.css";

// Mensaje para cuando no hay nada que mostrar todavía.
export default function TextoVacio({ children }: { children: ReactNode }) {
  return <p className={styles.vacio}>{children}</p>;
}
