import TarjetaDato from "@/components/molecules/TarjetaDato";
import { formatearPrecio } from "@/lib/formato";
import { resumirProductos } from "@/lib/resumen";
import { getProductos } from "@/services/servidor";
import styles from "@/styles/organisms/Dashboard.module.css";
import UltimosProductos from "./UltimosProductos";

// Las cifras generales y los últimos productos cargados.
export default async function ResumenPanel() {
  const resumen = resumirProductos(await getProductos());

  return (
    <>
      <div className={styles.datos}>
        <TarjetaDato etiqueta="Productos" valor={resumen.total} />
        <TarjetaDato etiqueta="Pizzas" valor={resumen.pizzas} color="tomate" />
        <TarjetaDato etiqueta="Empanadas" valor={resumen.empanadas} color="corteza" />
        <TarjetaDato
          etiqueta="Precio promedio"
          valor={resumen.precioPromedio === null ? "Sin datos" : formatearPrecio(resumen.precioPromedio)}
          color="albahaca"
        />
      </div>
      <UltimosProductos productos={resumen.ultimos} />
    </>
  );
}
