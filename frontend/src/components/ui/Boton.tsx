import type { ButtonHTMLAttributes } from "react";
import Icono from "./Icono";

type Props = ButtonHTMLAttributes<HTMLButtonElement> & {
  variante?: "primario" | "secundario" | "peligro";
  chico?: boolean; // versión compacta para usar dentro de tablas
  icono?: string;
};

export default function Boton({
  variante = "primario",
  chico = false,
  icono,
  className,
  type = "button",
  children,
  ...resto
}: Props) {
  const clases = [
    "btn",
    variante !== "primario" && `btn-${variante}`,
    chico && "btn-tabla",
    className,
  ]
    .filter(Boolean)
    .join(" ");

  return (
    <button type={type} className={clases} {...resto}>
      {icono && <Icono nombre={icono} izquierda />}
      {children}
    </button>
  );
}
