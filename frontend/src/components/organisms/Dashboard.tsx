import { Suspense } from "react";
import BarraCarga from "@/components/atoms/BarraCarga";
import Opcion from "@/components/molecules/Opcion";
import styles from "@/styles/organisms/Dashboard.module.css";
import ResumenPanel from "./ResumenPanel";

// Pantalla de inicio: el acceso al stock llega al instante y las cifras aparecen cuando las trae el servidor.
export default function Dashboard() {
  return (
    <div>
      <h2 className={styles.titulo}>Panel</h2>

      <div className={styles.acceso}>
        <Opcion href="/stock" titulo="Stock de hoy" descripcion="Cargar cuántas pizzas y empanadas hay para vender" />
      </div>

      <Suspense fallback={<BarraCarga descripcion="Cargando el panel" />}>
        <ResumenPanel />
      </Suspense>
    </div>
  );
}
