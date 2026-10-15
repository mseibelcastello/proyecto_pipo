import type { ReactNode } from "react";
import Cabecera from "@/components/organisms/Cabecera";
import Pie from "@/components/organisms/Pie";
import styles from "@/styles/templates/PlantillaLogin.module.css";

// Estructura de las pantallas sin sesión: cabecera solo con la marca, contenido centrado y pie.
export default function PlantillaLogin({ children }: { children: ReactNode }) {
  return (
    <>
      <Cabecera />
      <main className={styles.principal}>{children}</main>
      <Pie />
    </>
  );
}
