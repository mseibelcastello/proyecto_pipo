import Link from "next/link";
import type { ButtonHTMLAttributes, ReactNode } from "react";
import styles from "@/styles/atoms/ItemMenu.module.css";

type Comunes = {
  icono?: ReactNode; // dibujo a la izquierda del texto
  activo?: boolean; // la pantalla en la que se está
};

type PropsBoton = Comunes & ButtonHTMLAttributes<HTMLButtonElement> & { href?: undefined };
type PropsEnlace = Comunes & { href: string; children: ReactNode };

// Opción de un menú desplegable que ocupa todo el ancho del panel. Con "href" es un enlace; sin él, un botón.
export default function ItemMenu(props: PropsBoton | PropsEnlace) {
  const { icono, activo = false, ...resto } = props;
  const clases = `${styles.item}${activo ? ` ${styles.activo}` : ""}`;

  if (resto.href !== undefined) {
    return (
      <Link href={resto.href} className={clases} aria-current={activo ? "page" : undefined}>
        {icono}
        {resto.children}
      </Link>
    );
  }

  const { className, type = "button", children, ...atributos } = resto;
  return (
    <button type={type} className={`${clases}${className ? ` ${className}` : ""}`} {...atributos}>
      {icono}
      {children}
    </button>
  );
}
