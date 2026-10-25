"use client";

import { useRouter } from "next/navigation";
import { useState } from "react";
import Aviso from "@/components/atoms/Aviso";
import Boton from "@/components/atoms/Boton";
import Chip from "@/components/atoms/Chip";
import ChipTipo from "@/components/molecules/ChipTipo";
import { formatearPrecio } from "@/lib/formato";
import { eliminarProducto } from "@/services/api";
import styles from "@/styles/organisms/FilaProductoEditable.module.css";
import type { Producto } from "@/types/producto";
import type { StockItem } from "@/types/stock";
import FormularioProducto from "./FormularioProducto";

type Props = {
  producto: Producto;
  stock?: StockItem; // el stock de hoy de este producto, si se cargó
  onAviso: (texto: string) => void; // para contarle a la pantalla lo que se hizo ("guardado", "eliminado")
};

type Modo = "ver" | "editar" | "eliminar";

// Un producto con todo lo que se le puede hacer en el mismo lugar: editarlo (la fila se abre con el formulario)
// o eliminarlo (pide confirmación en la misma fila). No hace falta ir a otra pantalla.
export default function FilaProductoEditable({ producto, stock, onAviso }: Props) {
  const router = useRouter();
  const [modo, setModo] = useState<Modo>("ver");
  const [eliminando, setEliminando] = useState(false);
  const [error, setError] = useState("");

  async function eliminar() {
    setEliminando(true);
    setError("");
    try {
      await eliminarProducto(producto.id);
      onAviso(`"${producto.nombre}" se eliminó`);
      router.refresh();
    } catch {
      setError("No se pudo eliminar el producto. Probá de nuevo.");
      setEliminando(false);
    }
  }

  if (modo === "editar") {
    return (
      <li className={`${styles.fila} ${styles.editando}`}>
        <p className={styles.titulo}>Editando: {producto.nombre}</p>
        <FormularioProducto
          producto={producto}
          onGuardado={(guardado) => {
            setModo("ver");
            onAviso(`"${guardado.nombre}" se guardó`);
            router.refresh();
          }}
          onCancelar={() => setModo("ver")}
        />
      </li>
    );
  }

  return (
    <li className={styles.fila}>
      <div className={styles.datos}>
        <span className={styles.nombre}>{producto.nombre}</span>
        <div className={styles.detalles}>
          <ChipTipo tipo={producto.tipo} />
          <span className={styles.precio}>{formatearPrecio(producto.precio)}</span>
          <EstadoDeStock stock={stock} />
        </div>
      </div>

      {modo === "ver" ? (
        <div className={styles.acciones}>
          <Boton variante="secundario" chico onClick={() => setModo("editar")} aria-label={`Editar ${producto.nombre}`}>
            Editar
          </Boton>
          <Boton variante="secundario" chico onClick={() => setModo("eliminar")} aria-label={`Eliminar ${producto.nombre}`}>
            Eliminar
          </Boton>
        </div>
      ) : (
        <div className={styles.confirmacion}>
          <span>¿Eliminar para siempre?</span>
          <Boton variante="peligro" chico disabled={eliminando} onClick={eliminar}>
            {eliminando ? "Eliminando..." : "Sí, eliminar"}
          </Boton>
          <Boton variante="secundario" chico disabled={eliminando} onClick={() => setModo("ver")}>
            No
          </Boton>
        </div>
      )}

      {error && (
        <div className={styles.error}>
          <Aviso variante="error">{error}</Aviso>
        </div>
      )}
    </li>
  );
}

// Cuánto hay hoy de este producto, para verlo junto con su precio.
function EstadoDeStock({ stock }: { stock?: StockItem }) {
  if (!stock || stock.cantidadInicial === 0) {
    return <Chip variante="neutro">Sin stock cargado hoy</Chip>;
  }
  if (stock.cantidadDisponible === 0) {
    return <Chip variante="tomate">Agotado hoy</Chip>;
  }
  return (
    <Chip variante="neutro">
      Quedan {stock.cantidadDisponible} de {stock.cantidadInicial}
    </Chip>
  );
}
