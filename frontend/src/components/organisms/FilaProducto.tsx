"use client";

import { useRouter } from "next/navigation";
import { useState } from "react";
import Aviso from "@/components/atoms/Aviso";
import Boton from "@/components/atoms/Boton";
import ChipTipo from "@/components/molecules/ChipTipo";
import { formatearPrecio } from "@/lib/formato";
import { eliminarProducto } from "@/services/api";
import styles from "@/styles/organisms/FilaProducto.module.css";
import type { Producto } from "@/types/producto";
import FormularioProducto from "./FormularioProducto";

type Props = {
  producto: Producto;
  abierto: boolean; // la fila está desplegada
  onAlternar: () => void; // tocar la fila la abre o la cierra
  onAviso: (texto: string) => void; // para contarle a la pantalla lo que se hizo ("guardado", "eliminado")
};

// Un producto como recuadro tocable: al tocarlo se despliega con su detalle, donde se edita o se elimina. Desplegado
// muestra el formulario con los datos actuales; abajo, la opción de eliminar con confirmación.
export default function FilaProducto({ producto, abierto, onAlternar, onAviso }: Props) {
  const router = useRouter();
  const [confirmando, setConfirmando] = useState(false);
  const [eliminando, setEliminando] = useState(false);
  const [error, setError] = useState("");
  const idPanel = `producto-${producto.id}-detalle`;

  function cerrar() {
    setConfirmando(false);
    setError("");
    onAlternar();
  }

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

  return (
    <li className={`${styles.fila}${abierto ? ` ${styles.abierta}` : ""}`}>
      <button
        type="button"
        className={styles.cabecera}
        onClick={abierto ? cerrar : onAlternar}
        aria-expanded={abierto}
        aria-controls={idPanel}
      >
        <span className={styles.nombre}>{producto.nombre}</span>
        <ChipTipo tipo={producto.tipo} />
        <span className={styles.precio}>{formatearPrecio(producto.precio)}</span>
        <span className={styles.flecha} aria-hidden="true">
          ›
        </span>
      </button>

      {abierto && (
        <div id={idPanel} className={styles.detalle}>
          <FormularioProducto
            producto={producto}
            onGuardado={(guardado) => {
              setConfirmando(false);
              onAlternar();
              onAviso(`"${guardado.nombre}" se guardó`);
              router.refresh();
            }}
            onCancelar={cerrar}
          />

          <div className={styles.eliminar}>
            {!confirmando ? (
              <Boton variante="peligro" chico onClick={() => setConfirmando(true)}>
                Eliminar producto
              </Boton>
            ) : (
              <div className={styles.confirmacion}>
                <span>¿Eliminar &ldquo;{producto.nombre}&rdquo; para siempre?</span>
                <Boton variante="peligro" chico disabled={eliminando} onClick={eliminar}>
                  {eliminando ? "Eliminando..." : "Sí, eliminar"}
                </Boton>
                <Boton variante="secundario" chico disabled={eliminando} onClick={() => setConfirmando(false)}>
                  No
                </Boton>
              </div>
            )}
            {error && (
              <div className={styles.error}>
                <Aviso variante="error">{error}</Aviso>
              </div>
            )}
          </div>
        </div>
      )}
    </li>
  );
}
