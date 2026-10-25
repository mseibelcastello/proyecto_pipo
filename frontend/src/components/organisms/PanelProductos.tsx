"use client";

import { useRouter } from "next/navigation";
import { useState } from "react";
import Aviso from "@/components/atoms/Aviso";
import Boton from "@/components/atoms/Boton";
import TextoVacio from "@/components/atoms/TextoVacio";
import Tarjeta from "@/components/molecules/Tarjeta";
import styles from "@/styles/organisms/PanelProductos.module.css";
import type { Producto } from "@/types/producto";
import type { StockItem } from "@/types/stock";
import FilaProductoEditable from "./FilaProductoEditable";
import FormularioProducto from "./FormularioProducto";

type Props = {
  productos: Producto[];
  stock: StockItem[]; // el stock de hoy, para mostrar cuánto queda de cada producto
};

// Todo lo de productos en una sola pantalla: la lista, y desde ahí agregar, editar y eliminar. Un aviso
// cuenta lo último que se hizo, para saber que salió bien.
export default function PanelProductos({ productos, stock }: Props) {
  const router = useRouter();
  const [agregando, setAgregando] = useState(false);
  const [aviso, setAviso] = useState("");
  const stockPorProducto = new Map(stock.map((item) => [item.productoId, item]));

  return (
    <Tarjeta
      titulo="Productos"
      acciones={
        <Boton chico onClick={() => setAgregando(!agregando)} aria-expanded={agregando}>
          {agregando ? "Cerrar" : "Agregar producto"}
        </Boton>
      }
    >
      {aviso && (
        <div className={styles.aviso}>
          <Aviso variante="ok">{aviso}</Aviso>
        </div>
      )}

      {agregando && (
        <section className={styles.nuevo} aria-label="Agregar producto">
          <p className={styles.tituloNuevo}>Producto nuevo</p>
          <FormularioProducto
            onGuardado={(creado) => {
              setAviso(`"${creado.nombre}" se agregó`);
              router.refresh();
            }}
          />
        </section>
      )}

      {productos.length === 0 ? (
        <TextoVacio>Todavía no hay productos. Tocá «Agregar producto» para cargar el primero.</TextoVacio>
      ) : (
        <ul className={styles.lista}>
          {productos.map((producto) => (
            <FilaProductoEditable
              key={producto.id}
              producto={producto}
              stock={stockPorProducto.get(producto.id)}
              onAviso={setAviso}
            />
          ))}
        </ul>
      )}

      <div className={styles.pie}>
        <Boton href="/stock" variante="secundario">
          Cargar el stock de hoy
        </Boton>
      </div>
    </Tarjeta>
  );
}
