import { Suspense } from "react";
import CuadroRestablecer from "@/components/organisms/CuadroRestablecer";
import PlantillaLogin from "@/components/templates/PlantillaLogin";

export const metadata = {
  title: "Nueva contraseña - Pipo",
};

// El código viaja en el link del mail (?token=...). Los parámetros de la URL llegan como promesa: se leen dentro de Suspense.
async function Contenido({ searchParams }: { searchParams: Promise<{ token?: string }> }) {
  const { token } = await searchParams;
  return <CuadroRestablecer token={token ?? ""} />;
}

export default function Pagina({ searchParams }: { searchParams: Promise<{ token?: string }> }) {
  return (
    <PlantillaLogin>
      <Suspense>
        <Contenido searchParams={searchParams} />
      </Suspense>
    </PlantillaLogin>
  );
}
