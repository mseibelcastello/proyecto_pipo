import type { SelectHTMLAttributes } from "react";
import styles from "@/styles/atoms/Control.module.css";

export type OpcionSelector<T extends string> = { valor: T; etiqueta: string };

type Props<T extends string> = Omit<SelectHTMLAttributes<HTMLSelectElement>, "value" | "onChange"> & {
  valor: T;
  opciones: OpcionSelector<T>[];
  onCambio: (valor: T) => void;
  invalido?: boolean; // marca el campo con error
};

// Lista desplegable para elegir una de varias opciones.
export default function Selector<T extends string>({
  valor,
  opciones,
  onCambio,
  invalido = false,
  className,
  ...resto
}: Props<T>) {
  return (
    <select
      className={`${styles.control}${className ? ` ${className}` : ""}`}
      value={valor}
      onChange={(e) => onCambio(e.target.value as T)}
      aria-invalid={invalido}
      {...resto}
    >
      {opciones.map((opcion) => (
        <option key={opcion.valor} value={opcion.valor}>
          {opcion.etiqueta}
        </option>
      ))}
    </select>
  );
}
