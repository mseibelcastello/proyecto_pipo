import { Suspense } from "react";
import TarjetaCargando from "@/components/molecules/TarjetaCargando";
import ListaUsuarios from "@/components/organisms/ListaUsuarios";
import PlantillaPanel from "@/components/templates/PlantillaPanel";

export const metadata = {
  title: "Usuarios - Pipo",
};

export default function Usuarios() {
  return (
    <PlantillaPanel>
      <Suspense fallback={<TarjetaCargando titulo="Usuarios" descripcion="Cargando los usuarios" />}>
        <ListaUsuarios />
      </Suspense>
    </PlantillaPanel>
  );
}
