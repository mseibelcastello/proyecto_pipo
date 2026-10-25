import { Suspense } from "react";
import BarraCarga from "@/components/atoms/BarraCarga";
import Boton from "@/components/atoms/Boton";
import TextoVacio from "@/components/atoms/TextoVacio";
import FilaProducto from "@/components/molecules/FilaProducto";
import Tarjeta from "@/components/molecules/Tarjeta";
import { getProductos } from "@/services/servidor";
import styles from "@/styles/organisms/ListaProductos.module.css";

type Accion = "editar" | "eliminar";

const TITULOS = {
  editar: "¿Qué producto querés editar?",
  eliminar: "¿Qué producto querés eliminar?",
};

// Sin acción, la lista solo se mira. Con acción, tocar un producto lleva a esa acción.
async function Filas({ accion }: { accion?: Accion }) {
  const productos = await getProductos();

  if (productos.length === 0) {
    return <TextoVacio>Todavía no hay productos.</TextoVacio>;
  }
  return (
    <ul className={styles.lista}>
      {productos.map((producto) => (
        <FilaProducto
          key={producto.id}
          producto={producto}
          href={accion ? `/productos/${accion}/${producto.id}` : undefined}
        />
      ))}
    </ul>
  );
}

// La tarjeta y el botón llegan al instante; la lista aparece cuando el servidor trae los productos.
export default function ListaProductos({ accion }: { accion?: Accion }) {
  return (
    <Tarjeta titulo={accion ? TITULOS[accion] : "Productos"}>
      <Suspense fallback={<BarraCarga descripcion="Cargando productos" />}>
        <Filas accion={accion} />
      </Suspense>
      <div className={styles.volver}>
        <Boton href="/productos" variante="secundario" grande>
          Volver
        </Boton>
      </div>
    </Tarjeta>
  );
}
