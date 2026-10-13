import type { ButtonHTMLAttributes } from "react";
import { clasesBoton, type VarianteBoton } from "./clasesBoton";

type Props = ButtonHTMLAttributes<HTMLButtonElement> & {
  variante?: VarianteBoton;
  chico?: boolean; // versión compacta para usar dentro de tablas y barras
  bloque?: boolean; // ocupa todo el ancho disponible
};

export default function Boton({
  variante = "primario",
  chico = false,
  bloque = false,
  className,
  type = "button",
  children,
  ...resto
}: Props) {
  return (
    <button type={type} className={clasesBoton({ variante, chico, bloque, extra: className })} {...resto}>
      {children}
    </button>
  );
}
