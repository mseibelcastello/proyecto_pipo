import Link from "next/link";
import type { ReactNode } from "react";
import styles from "@/styles/atoms/EnlaceNavegacion.module.css";

type Props = {
  href: string;
  activo: boolean; // la pantalla en la que se está
  icono?: ReactNode;
  children: ReactNode;
};

// Enlace de la barra de navegación de la cabecera (pantallas grandes).
export default function EnlaceNavegacion({ href, activo, icono, children }: Props) {
  return (
    <Link
      href={href}
      className={`${styles.enlace}${activo ? ` ${styles.activo}` : ""}`}
      aria-current={activo ? "page" : undefined}
    >
      {icono}
      {children}
    </Link>
  );
}
