import { Suspense } from "react";
import TarjetaCargando from "@/components/molecules/TarjetaCargando";
import ProductosPantalla from "@/components/organisms/ProductosPantalla";
import PlantillaPanel from "@/components/templates/PlantillaPanel";

export const metadata = {
  title: "Productos - Pipo",
};

export default function Productos() {
  return (
    <PlantillaPanel>
      <Suspense fallback={<TarjetaCargando titulo="Productos" descripcion="Cargando los productos" />}>
        <ProductosPantalla />
      </Suspense>
    </PlantillaPanel>
  );
}
