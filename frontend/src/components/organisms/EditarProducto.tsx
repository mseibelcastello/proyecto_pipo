"use client";

import { useRouter } from "next/navigation";
import Aviso from "@/components/atoms/Aviso";
import BarraCarga from "@/components/atoms/BarraCarga";
import Tarjeta from "@/components/molecules/Tarjeta";
import { useProductos } from "@/hooks/useProductos";
import FormularioProducto from "./FormularioProducto";

// Edición de un producto: al guardar vuelve a la lista.
export default function EditarProducto({ id }: { id: number }) {
  const router = useRouter();
  const { estado, productos } = useProductos();
  const producto = productos.find((p) => p.id === id);

  return (
    <Tarjeta titulo="Editar producto" subtitulo={producto?.nombre} destacada>
      {estado === "cargando" && <BarraCarga descripcion="Cargando producto" />}
      {estado === "error" && <Aviso variante="error">No se pudo cargar el producto.</Aviso>}
      {estado === "listo" && !producto && <Aviso variante="error">Ese producto ya no existe.</Aviso>}
      {producto && (
        <FormularioProducto
          producto={producto}
          onGuardado={() => router.push("/productos/lista")}
          onCancelar={() => router.push("/productos/editar")}
        />
      )}
    </Tarjeta>
  );
}
