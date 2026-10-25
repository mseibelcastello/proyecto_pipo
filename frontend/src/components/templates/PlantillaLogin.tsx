import type { ReactNode } from "react";
import Cabecera from "@/components/organisms/Cabecera";
import Pie from "@/components/molecules/Pie";
import styles from "@/styles/templates/PlantillaLogin.module.css";

// Estructura de las pantallas sin sesión: una tarjeta grande con la cabecera (solo la marca),
// el contenido centrado y el pie como subtarjetas.
export default function PlantillaLogin({ children }: { children: ReactNode }) {
  return (
    <div className={styles.hoja}>
      <Cabecera />
      <main className={styles.principal}>{children}</main>
      <Pie />
    </div>
  );
}
