import { Suspense } from "react";
import EditarProducto from "@/components/organisms/EditarProducto";
import PlantillaPanel from "@/components/templates/PlantillaPanel";

export const metadata = {
  title: "Editar producto - Pipo",
};

// En Next los parámetros de la ruta llegan como promesa: se leen dentro de Suspense.
async function Contenido({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  return <EditarProducto id={Number(id)} />;
}

export default function Pagina({ params }: { params: Promise<{ id: string }> }) {
  return (
    <PlantillaPanel>
      <Suspense>
        <Contenido params={params} />
      </Suspense>
    </PlantillaPanel>
  );
}
