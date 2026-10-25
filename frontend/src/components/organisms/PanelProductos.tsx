"use client";

import { useRouter } from "next/navigation";
import { useState } from "react";
import Aviso from "@/components/atoms/Aviso";
import Boton from "@/components/atoms/Boton";
import TextoVacio from "@/components/atoms/TextoVacio";
import Tarjeta from "@/components/molecules/Tarjeta";
import styles from "@/styles/organisms/PanelProductos.module.css";
import type { Producto } from "@/types/producto";
import FilaProducto from "./FilaProducto";
import FormularioProducto from "./FormularioProducto";

// Todo lo de productos en una sola pantalla: la lista de recuadros, que se despliegan para ver el detalle y editar o
// eliminar, y el botón para agregar. Un aviso cuenta lo último que se hizo, para saber que salió bien.
export default function PanelProductos({ productos }: { productos: Producto[] }) {
  const router = useRouter();
  const [agregando, setAgregando] = useState(false);
  // Un solo producto desplegado a la vez: al abrir otro, se cierra el anterior.
  const [abierto, setAbierto] = useState<number | null>(null);
  const [aviso, setAviso] = useState("");

  function alternarAgregar() {
    setAgregando(!agregando);
    setAbierto(null);
  }

  return (
    <Tarjeta
      titulo="Productos"
      subtitulo={productos.length > 0 ? "Tocá un producto para ver su detalle, editarlo o eliminarlo." : undefined}
      acciones={
        <Boton chico onClick={alternarAgregar} aria-expanded={agregando}>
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
            <FilaProducto
              key={producto.id}
              producto={producto}
              abierto={abierto === producto.id}
              onAlternar={() => {
                setAbierto(abierto === producto.id ? null : producto.id);
                setAviso("");
              }}
              onAviso={setAviso}
            />
          ))}
        </ul>
      )}
    </Tarjeta>
  );
}
