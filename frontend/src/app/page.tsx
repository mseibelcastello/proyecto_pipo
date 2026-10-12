import { Suspense } from "react";
import EstadoBackend from "@/components/EstadoBackend";
import ListaProductos from "@/components/ListaProductos";
import styles from "./page.module.css";

export default function Home() {
  return (
    <div className={styles.page}>
      <main className={styles.main}>
        <h1>Pipo</h1>
        <Suspense fallback={<p>Conectando con el backend...</p>}>
          <EstadoBackend />
        </Suspense>
        <h2>Productos</h2>
        <Suspense fallback={<p>Cargando productos...</p>}>
          <ListaProductos />
        </Suspense>
      </main>
    </div>
  );
}
