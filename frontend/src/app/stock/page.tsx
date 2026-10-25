import { Suspense } from "react";
import TarjetaCargando from "@/components/molecules/TarjetaCargando";
import StockDelDia from "@/components/organisms/StockDelDia";
import PlantillaPanel from "@/components/templates/PlantillaPanel";

export const metadata = {
  title: "Stock de hoy - Pipo",
};

export default function Stock() {
  return (
    <PlantillaPanel>
      <Suspense fallback={<TarjetaCargando titulo="Stock de hoy" descripcion="Cargando el stock" />}>
        <StockDelDia />
      </Suspense>
    </PlantillaPanel>
  );
}
