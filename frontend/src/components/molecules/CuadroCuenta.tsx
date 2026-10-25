import type { ReactNode } from "react";
import FranjaCuadros from "@/components/atoms/FranjaCuadros";
import styles from "@/styles/molecules/CuadroCuenta.module.css";

type Props = {
  id: string; // para enlazar el título con la sección (aria-labelledby)
  titulo: string;
  children: ReactNode;
};

// Cuadro centrado de las pantallas sin sesión, con la franja de cuadros de mantel en el borde superior.
export default function CuadroCuenta({ id, titulo, children }: Props) {
  return (
    <section className={styles.cuadro} aria-labelledby={id}>
      <FranjaCuadros />
      <div className={styles.contenido}>
        <h2 id={id} className={styles.titulo}>
          {titulo}
        </h2>
        {children}
      </div>
    </section>
  );
}
