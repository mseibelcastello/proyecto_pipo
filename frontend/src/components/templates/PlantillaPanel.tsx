import type { ReactNode } from "react";
import BotonSesion from "@/components/organisms/BotonSesion";
import Cabecera from "@/components/organisms/Cabecera";
import MenuNavegacion from "@/components/organisms/MenuNavegacion";
import Pie from "@/components/organisms/Pie";
import styles from "@/styles/templates/PlantillaPanel.module.css";

// Estructura de las pantallas con sesión: una tarjeta grande con la cabecera (menú y botón de
// sesión), el contenido y el pie como subtarjetas.
export default function PlantillaPanel({ children }: { children: ReactNode }) {
  return (
    <div className={styles.hoja}>
      <Cabecera menu={<MenuNavegacion />}>
        <BotonSesion />
      </Cabecera>
      <main className={styles.principal}>{children}</main>
      <Pie />
    </div>
  );
}
