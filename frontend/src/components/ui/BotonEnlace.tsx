import Link from "next/link";
import type { ReactNode } from "react";
import { clasesBoton, type VarianteBoton } from "./clasesBoton";

type Props = {
  href: string;
  variante?: VarianteBoton;
  chico?: boolean;
  children: ReactNode;
};

// Navega a otra pantalla pero se ve como un botón.
export default function BotonEnlace({ href, variante = "secundario", chico = false, children }: Props) {
  return (
    <Link href={href} className={clasesBoton({ variante, chico })}>
      {children}
    </Link>
  );
}
