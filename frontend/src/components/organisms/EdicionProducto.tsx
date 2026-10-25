"use client";

import { useRouter } from "next/navigation";
import type { Producto } from "@/types/producto";
import FormularioProducto from "./FormularioProducto";

// El formulario de edición: al guardar vuelve a la lista.
export default function EdicionProducto({ producto }: { producto: Producto }) {
  const router = useRouter();

  return (
    <FormularioProducto
      producto={producto}
      onGuardado={() => router.push("/productos/lista")}
      onCancelar={() => router.push("/productos/editar")}
    />
  );
}
