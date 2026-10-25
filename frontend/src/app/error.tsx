"use client";

import Aviso from "@/components/atoms/Aviso";
import Boton from "@/components/atoms/Boton";
import Tarjeta from "@/components/molecules/Tarjeta";
import styles from "@/styles/organisms/AccionProducto.module.css";

// Si el servidor no consigue los datos de una pantalla (por ejemplo, el backend está apagado).
export default function Falla({ reset }: { error: Error; reset: () => void }) {
  return (
    <Tarjeta titulo="No se pudo cargar la pantalla">
      <Aviso variante="error">Revisá que el backend esté corriendo e intentá de nuevo.</Aviso>
      <div className={styles.botones}>
        <Boton grande onClick={reset}>
          Reintentar
        </Boton>
        <Boton href="/" variante="secundario" grande>
          Ir al inicio
        </Boton>
      </div>
    </Tarjeta>
  );
}
