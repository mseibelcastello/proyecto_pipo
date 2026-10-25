import type { ReactNode } from "react";
import FranjaCuadros from "@/components/atoms/FranjaCuadros";
import LogoPipo from "@/components/atoms/LogoPipo";
import styles from "@/styles/organisms/Cabecera.module.css";

type Props = {
  menu?: ReactNode; // a la izquierda, antes de la marca (el menú hamburguesa, en pantallas chicas)
  enlaces?: ReactNode; // después de la marca (la barra de navegación, en pantallas grandes)
  children?: ReactNode; // a la derecha (lo de la sesión)
};

// Parte de arriba de todas las pantallas: una tarjeta centrada con el menú, la marca y la sesión,
// y la franja de cuadros de mantel en el borde inferior.
export default function Cabecera({ menu, enlaces, children }: Props) {
  return (
    <header className={styles.cabecera}>
      <div className={styles.contenido}>
        <div className={styles.izquierda}>
          {menu}
          <div className={styles.marca}>
            <LogoPipo />
            <div className={styles.textos}>
              <h1 className={styles.nombre}>Pipo</h1>
              <p className={styles.lema}>Pizzas y empanadas</p>
            </div>
          </div>
        </div>
        {enlaces && <div className={styles.enlaces}>{enlaces}</div>}
        {children && <div className={styles.derecha}>{children}</div>}
      </div>
      {/* Solo la franja se recorta con las esquinas redondeadas: el menú desplegable tiene que poder salir de la tarjeta. */}
      <div className={styles.franja}>
        <FranjaCuadros />
      </div>
    </header>
  );
}
