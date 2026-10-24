import type { InputHTMLAttributes } from "react";
import styles from "@/styles/atoms/Control.module.css";

type Props = InputHTMLAttributes<HTMLInputElement> & {
  invalido?: boolean; // marca el campo con error
};

// Campo de una sola línea (texto, número, contraseña).
export default function Entrada({ invalido = false, className, ...resto }: Props) {
  return (
    <input
      className={`${styles.control}${className ? ` ${className}` : ""}`}
      aria-invalid={invalido}
      {...resto}
    />
  );
}
