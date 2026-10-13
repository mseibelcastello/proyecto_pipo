import type { ReactNode } from "react";
import Icono from "./Icono";

type Props = {
  variante?: "ok" | "error";
  icono?: string;
  titulo?: string; // texto de ayuda al pasar el mouse
  children: ReactNode;
};

export default function Pildora({ variante, icono, titulo, children }: Props) {
  return (
    <span className={`estado${variante ? ` estado--${variante}` : ""}`} title={titulo}>
      {icono && <Icono nombre={icono} />}
      {children}
    </span>
  );
}
