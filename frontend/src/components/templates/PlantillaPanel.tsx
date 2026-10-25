import { Suspense, type ReactNode } from "react";
import Cabecera from "@/components/organisms/Cabecera";
import CabeceraConSesion from "@/components/organisms/CabeceraConSesion";
import Pie from "@/components/organisms/Pie";
import styles from "@/styles/templates/PlantillaPanel.module.css";

// Estructura de las pantallas con sesión: una tarjeta grande con la cabecera (menú y botón de
// sesión), el contenido y el pie como subtarjetas. La cabecera espera al usuario para armar el menú;
// mientras tanto se muestra sin menú ni botón.
export default function PlantillaPanel({ children }: { children: ReactNode }) {
  return (
    <div className={styles.hoja}>
      <Suspense fallback={<Cabecera />}>
        <CabeceraConSesion />
      </Suspense>
      <main className={styles.principal}>{children}</main>
      <Pie />
    </div>
  );
}
