import OpcionesProductos from "@/components/organisms/OpcionesProductos";
import PlantillaPanel from "@/components/templates/PlantillaPanel";

export const metadata = {
  title: "Productos - Pipo",
};

export default function Productos() {
  return (
    <PlantillaPanel>
      <OpcionesProductos />
    </PlantillaPanel>
  );
}
