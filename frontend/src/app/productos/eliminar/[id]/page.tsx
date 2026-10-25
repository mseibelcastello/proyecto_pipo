import { Suspense } from "react";
import TarjetaCargando from "@/components/molecules/TarjetaCargando";
import EliminarProducto from "@/components/organisms/EliminarProducto";
import PlantillaPanel from "@/components/templates/PlantillaPanel";

export const metadata = {
  title: "Eliminar producto - Pipo",
};

// En Next los parámetros de la ruta llegan como promesa: se leen dentro de Suspense.
async function Contenido({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  return <EliminarProducto id={Number(id)} />;
}

export default function Pagina({ params }: { params: Promise<{ id: string }> }) {
  return (
    <PlantillaPanel>
      <Suspense fallback={<TarjetaCargando titulo="Eliminar producto" descripcion="Cargando producto" />}>
        <Contenido params={params} />
      </Suspense>
    </PlantillaPanel>
  );
}
