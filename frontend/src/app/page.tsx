import { Suspense } from "react";
import BarraUsuario from "@/components/BarraUsuario";
import EstadoBackend from "@/components/EstadoBackend";
import SeccionProductos from "@/components/SeccionProductos";
import styles from "./page.module.css";

export default function Home() {
  return (
    <div className={styles.page}>
      <main className={styles.main}>
        <h1>Pipo</h1>
        <BarraUsuario />
        <Suspense fallback={<p>Conectando con el backend...</p>}>
          <EstadoBackend />
        </Suspense>
        <h2>Productos</h2>
        <SeccionProductos />
      </main>
    </div>
  );
}
