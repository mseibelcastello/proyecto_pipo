import type { ReactNode } from "react";
import styles from "@/styles/ui/Pildora.module.css";

type Props = {
  variante?: "neutra" | "ok" | "error";
  titulo?: string; // texto de ayuda al pasar el mouse
  children: ReactNode;
};

export default function Pildora({ variante = "neutra", titulo, children }: Props) {
  return (
    <span className={`${styles.pildora} ${styles[variante]}`} title={titulo}>
      {children}
    </span>
  );
}
