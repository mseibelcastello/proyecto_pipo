import Link from "next/link";
import type { ButtonHTMLAttributes, ReactNode } from "react";
import styles from "@/styles/atoms/Boton.module.css";

type Comunes = {
  variante?: "primario" | "secundario" | "peligro";
  chico?: boolean; // versión compacta para usar dentro de tablas y barras
  grande?: boolean; // versión más alta y ancha, para las acciones principales
  bloque?: boolean; // ocupa todo el ancho disponible
};

type PropsBoton = Comunes & ButtonHTMLAttributes<HTMLButtonElement> & { href?: undefined };
type PropsEnlace = Comunes & { href: string; children: ReactNode };

// Botón de la interfaz. Con "href" navega a otra pantalla (es un enlace), pero se ve igual que un botón.
export default function Boton({
  variante = "primario",
  chico = false,
  grande = false,
  bloque = false,
  ...props
}: PropsBoton | PropsEnlace) {
  const clases = (extra?: string) =>
    [styles.boton, styles[variante], chico && styles.chico, grande && styles.grande, bloque && styles.bloque, extra]
      .filter(Boolean)
      .join(" ");

  if (props.href !== undefined) {
    return (
      <Link href={props.href} className={clases()}>
        {props.children}
      </Link>
    );
  }

  const { className, type = "button", ...atributos } = props;
  return <button type={type} className={clases(className)} {...atributos} />;
}
