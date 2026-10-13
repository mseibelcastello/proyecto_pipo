import type { ReactNode } from "react";
import FranjaCuadros from "@/components/ui/FranjaCuadros";
import Marca from "./Marca";
import styles from "@/styles/layout/Cabecera.module.css";

type Props = {
  menu?: ReactNode; // a la izquierda, antes de la marca (el menú hamburguesa)
  children?: ReactNode; // a la derecha (lo de la sesión)
};

export default function Cabecera({ menu, children }: Props) {
  return (
    <header className={styles.cabecera}>
      <div className={styles.contenido}>
        <div className={styles.izquierda}>
          {menu}
          <Marca />
        </div>
        {children && <div className={styles.derecha}>{children}</div>}
      </div>
      <FranjaCuadros />
    </header>
  );
}
