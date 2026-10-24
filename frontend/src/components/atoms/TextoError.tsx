import type { HTMLAttributes } from "react";
import styles from "@/styles/atoms/TextoError.module.css";

// Mensaje de error que va debajo de un campo.
export default function TextoError({ className, ...resto }: HTMLAttributes<HTMLSpanElement>) {
  return <span className={`${styles.error}${className ? ` ${className}` : ""}`} {...resto} />;
}
