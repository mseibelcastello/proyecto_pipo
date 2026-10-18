"use client";

import Aviso from "@/components/atoms/Aviso";
import BarraCarga from "@/components/atoms/BarraCarga";
import Boton from "@/components/atoms/Boton";
import TextoVacio from "@/components/atoms/TextoVacio";
import FilaProducto from "@/components/molecules/FilaProducto";
import Tarjeta from "@/components/molecules/Tarjeta";
import { useProductos } from "@/hooks/useProductos";
import styles from "@/styles/organisms/ListaProductos.module.css";

type Props = {
  // Sin acción, la lista solo se mira. Con acción, tocar un producto lleva a esa acción.
  accion?: "editar" | "eliminar";
};

const TITULOS = {
  editar: "¿Qué producto querés editar?",
  eliminar: "¿Qué producto querés eliminar?",
};

export default function ListaProductos({ accion }: Props) {
  const { estado, productos } = useProductos();

  return (
    <Tarjeta titulo={accion ? TITULOS[accion] : "Productos"}>
      {estado === "cargando" && <BarraCarga descripcion="Cargando productos" />}
      {estado === "error" && (
        <Aviso variante="error">
          No se pudieron cargar los productos. Revisá que el backend esté corriendo e intentá de nuevo.
        </Aviso>
      )}
      {estado === "listo" && productos.length === 0 && (
        <TextoVacio>Todavía no hay productos.</TextoVacio>
      )}
      {estado === "listo" && productos.length > 0 && (
        <ul className={styles.lista}>
          {productos.map((producto) => (
            <FilaProducto
              key={producto.id}
              producto={producto}
              href={accion ? `/productos/${accion}/${producto.id}` : undefined}
            />
          ))}
        </ul>
      )}
      <div className={styles.volver}>
        <Boton href="/productos" variante="secundario" grande>
          Volver
        </Boton>
      </div>
    </Tarjeta>
  );
}
