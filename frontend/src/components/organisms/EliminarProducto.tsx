"use client";

import { useRouter } from "next/navigation";
import { useState } from "react";
import Aviso from "@/components/atoms/Aviso";
import BarraCarga from "@/components/atoms/BarraCarga";
import Boton from "@/components/atoms/Boton";
import Tarjeta from "@/components/molecules/Tarjeta";
import { useProductos } from "@/hooks/useProductos";
import { eliminarProducto } from "@/services/api";
import styles from "@/styles/organisms/AccionProducto.module.css";

// Confirmación para eliminar un producto: al confirmar vuelve a la lista.
export default function EliminarProducto({ id }: { id: number }) {
  const router = useRouter();
  const { estado, productos } = useProductos();
  const [eliminando, setEliminando] = useState(false);
  const [error, setError] = useState("");
  const producto = productos.find((p) => p.id === id);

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
    <Tarjeta titulo="Eliminar producto" subtitulo={producto?.nombre}>
      {estado === "cargando" && <BarraCarga descripcion="Cargando producto" />}
      {estado === "error" && <Aviso variante="error">No se pudo cargar el producto.</Aviso>}
      {estado === "listo" && !producto && <Aviso variante="error">Ese producto ya no existe.</Aviso>}
      {error && <Aviso variante="error">{error}</Aviso>}
      {producto && (
        <>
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
      )}
    </Tarjeta>
  );
}
