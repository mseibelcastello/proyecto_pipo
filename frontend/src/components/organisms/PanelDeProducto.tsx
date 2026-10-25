"use client";

import { useRouter } from "next/navigation";
import { useState } from "react";
import Aviso from "@/components/atoms/Aviso";
import Boton from "@/components/atoms/Boton";
import ChipTipo from "@/components/molecules/ChipTipo";
import { formatearPrecio } from "@/lib/formato";
import { eliminarProducto } from "@/services/api";
import lateral from "@/styles/organisms/PanelLateral.module.css";
import styles from "@/styles/organisms/PanelDeProducto.module.css";
import type { Producto } from "@/types/producto";
import FormularioProducto from "./FormularioProducto";
import PanelLateral from "./PanelLateral";

type Props = {
  producto?: Producto; // el producto que se ve y se edita; sin él, el panel es para crear uno nuevo
  onCerrar: () => void;
  onAviso: (texto: string) => void; // para contarle a la pantalla lo que se hizo ("guardado", "eliminado")
};

// El panel lateral de un producto: se ven sus datos, se editan y se puede eliminar (o, sin producto, se crea uno).
export default function PanelDeProducto({ producto, onCerrar, onAviso }: Props) {
  const router = useRouter();
  const [confirmando, setConfirmando] = useState(false);
  const [eliminando, setEliminando] = useState(false);
  const [error, setError] = useState("");
  const nuevo = producto === undefined;

  return (
    <PanelLateral
      etiqueta={producto ? <ChipTipo tipo={producto.tipo} /> : <span className={lateral.etiqueta}>Nuevo</span>}
      titulo={producto ? producto.nombre : "Producto nuevo"}
      subtitulo={producto && <p className={lateral.precio}>{formatearPrecio(producto.precio)}</p>}
      onCerrar={onCerrar}
    >
      {(cerrar) => {
        async function eliminar() {
          if (!producto) {
            return;
          }
          setEliminando(true);
          setError("");
          try {
            await eliminarProducto(producto.id);
            onAviso(`"${producto.nombre}" se eliminó`);
            router.refresh();
            cerrar();
          } catch {
            setError("No se pudo eliminar el producto. Probá de nuevo.");
            setEliminando(false);
          }
        }

        return (
          <>
            <p className={lateral.seccion}>{nuevo ? "Datos del producto" : "Editar datos"}</p>

            <FormularioProducto
              producto={producto}
              apilado
              onGuardado={(guardado) => {
                onAviso(`"${guardado.nombre}" se ${nuevo ? "agregó" : "guardó"}`);
                router.refresh();
                cerrar();
              }}
            />

            {producto && (
              <div className={styles.eliminar}>
                {!confirmando ? (
                  <Boton variante="peligro" grande bloque onClick={() => setConfirmando(true)}>
                    Eliminar producto
                  </Boton>
                ) : (
                  <>
                    <p className={styles.pregunta}>¿Eliminar «{producto.nombre}» para siempre?</p>
                    <div className={styles.dos}>
                      <Boton variante="peligro" grande bloque disabled={eliminando} onClick={eliminar}>
                        {eliminando ? "Eliminando..." : "Sí, eliminar"}
                      </Boton>
                      <Boton variante="secundario" grande bloque disabled={eliminando} onClick={() => setConfirmando(false)}>
                        No, volver
                      </Boton>
                    </div>
                  </>
                )}
                {error && (
                  <div className={styles.error}>
                    <Aviso variante="error">{error}</Aviso>
                  </div>
                )}
              </div>
            )}
          </>
        );
      }}
    </PanelLateral>
  );
}
