"use client";

import { useRouter } from "next/navigation";
import { useState } from "react";
import Aviso from "@/components/atoms/Aviso";
import Boton from "@/components/atoms/Boton";
import { eliminarProducto } from "@/services/api";
import styles from "@/styles/organisms/AccionProducto.module.css";

// Pregunta si está seguro y, al confirmar, elimina el producto y vuelve a la lista.
export default function ConfirmarEliminacion({ id }: { id: number }) {
  const router = useRouter();
  const [eliminando, setEliminando] = useState(false);
  const [error, setError] = useState("");

  async function confirmar() {
    setEliminando(true);
    setError("");
    try {
      await eliminarProducto(id);
      router.push("/productos/lista");
    } catch {
      setError("No se pudo eliminar el producto. Probá de nuevo.");
      setEliminando(false);
    }
  }

  return (
    <>
      {error && <Aviso variante="error">{error}</Aviso>}
      <p>Se va a eliminar para siempre. ¿Seguro?</p>
      <div className={styles.botones}>
        <Boton variante="peligro" grande onClick={confirmar} disabled={eliminando}>
          {eliminando ? "Eliminando..." : "Sí, eliminar"}
        </Boton>
        <Boton href="/productos/eliminar" variante="secundario" grande>
          No, volver
        </Boton>
      </div>
    </>
  );
}
