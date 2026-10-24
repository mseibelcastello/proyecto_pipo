import type { LabelHTMLAttributes } from "react";
import styles from "@/styles/atoms/Etiqueta.module.css";

// Nombre de un campo de formulario.
export default function Etiqueta({ className, ...resto }: LabelHTMLAttributes<HTMLLabelElement>) {
  return <label className={`${styles.etiqueta}${className ? ` ${className}` : ""}`} {...resto} />;
}
