"use client";

import { useState } from "react";
import Aviso from "@/components/atoms/Aviso";
import Boton from "@/components/atoms/Boton";
import TextoVacio from "@/components/atoms/TextoVacio";
import FilaProducto from "@/components/molecules/FilaProducto";
import Tarjeta from "@/components/molecules/Tarjeta";
import styles from "@/styles/organisms/PanelProductos.module.css";
import type { Producto } from "@/types/producto";
import PanelDeProducto from "./PanelDeProducto";

// Qué hay abierto en el panel lateral: un producto de la lista, o el formulario de uno nuevo.
type Abierto = { tipo: "producto"; id: number } | { tipo: "nuevo" } | null;

// La pantalla de productos: la lista de recuadros y el botón para agregar. Tocar un producto (o el botón) abre el
// panel lateral. Un aviso cuenta lo último que se hizo, para saber que salió bien.
export default function PanelProductos({ productos }: { productos: Producto[] }) {
  const [abierto, setAbierto] = useState<Abierto>(null);
  const [aviso, setAviso] = useState("");

  // Se busca en la lista actual: si el producto se eliminó (o ya no existe), el panel se cierra solo.
  const elegido = abierto?.tipo === "producto" ? productos.find((p) => p.id === abierto.id) : undefined;

  function abrir(nuevo: Abierto) {
    setAviso("");
    setAbierto(nuevo);
  }

  return (
    <Tarjeta
      titulo="Productos"
      subtitulo={productos.length > 0 ? "Tocá un producto para ver su detalle, editarlo o eliminarlo." : undefined}
      acciones={
        <Boton chico onClick={() => abrir({ tipo: "nuevo" })} aria-haspopup="dialog">
          Agregar producto
        </Boton>
      }
    >
      {aviso && (
        <div className={styles.aviso}>
          <Aviso variante="ok">{aviso}</Aviso>
        </div>
      )}

      {productos.length === 0 ? (
        <TextoVacio>Todavía no hay productos. Tocá «Agregar producto» para cargar el primero.</TextoVacio>
      ) : (
        <ul className={styles.lista}>
          {productos.map((producto) => (
            <FilaProducto
              key={producto.id}
              producto={producto}
              activa={elegido?.id === producto.id}
              onElegir={() => abrir({ tipo: "producto", id: producto.id })}
            />
          ))}
        </ul>
      )}

      {abierto?.tipo === "nuevo" && (
        <PanelDeProducto key="nuevo" onCerrar={() => setAbierto(null)} onAviso={setAviso} />
      )}
      {elegido && (
        <PanelDeProducto key={elegido.id} producto={elegido} onCerrar={() => setAbierto(null)} onAviso={setAviso} />
      )}
    </Tarjeta>
  );
}
