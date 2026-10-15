import type { ReactNode } from "react";
import FranjaCuadros from "@/components/atoms/FranjaCuadros";
import styles from "@/styles/organisms/Cabecera.module.css";

type Props = {
  menu?: ReactNode; // a la izquierda, antes de la marca (el menú hamburguesa)
  children?: ReactNode; // a la derecha (lo de la sesión)
};

// Parte de arriba de todas las pantallas: menú, marca y sesión, con la franja de cuadros debajo.
export default function Cabecera({ menu, children }: Props) {
  return (
    <header className={styles.cabecera}>
      <div className={styles.contenido}>
        <div className={styles.izquierda}>
          {menu}
          <div className={styles.marca}>
            <h1 className={styles.nombre}>Pipo</h1>
            <p className={styles.lema}>Pizzas y empanadas</p>
          </div>
        </div>
        {children && <div className={styles.derecha}>{children}</div>}
      </div>
      <FranjaCuadros />
    </header>
  );
}
