import Link from "next/link";
import type { ButtonHTMLAttributes, ReactNode } from "react";
import styles from "@/styles/atoms/ItemMenu.module.css";

type PropsBoton = ButtonHTMLAttributes<HTMLButtonElement> & { href?: undefined };
type PropsEnlace = { href: string; children: ReactNode };

// Opción de un menú desplegable que ocupa todo el ancho del panel. Con "href" es un enlace; sin él, un botón.
export default function ItemMenu(props: PropsBoton | PropsEnlace) {
  if (props.href !== undefined) {
    return (
      <Link href={props.href} className={styles.item}>
        {props.children}
      </Link>
    );
  }

  const { className, type = "button", ...resto } = props;
  return <button type={type} className={`${styles.item}${className ? ` ${className}` : ""}`} {...resto} />;
}
