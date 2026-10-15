import type { ReactNode } from "react";
import styles from "@/styles/atoms/Aviso.module.css";

type Props = {
  variante: "error" | "ok";
  // Cómo lo anuncian los lectores de pantalla. Por defecto: "alert" para errores y "status" para el resto.
  rol?: "alert" | "status";
  children: ReactNode;
};

export default function Aviso({ variante, rol, children }: Props) {
  return (
    <p className={`${styles.aviso} ${styles[variante]}`} role={rol ?? (variante === "error" ? "alert" : "status")}>
      {children}
    </p>
  );
}
