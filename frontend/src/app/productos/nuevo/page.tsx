import NuevoProducto from "@/components/organisms/NuevoProducto";
import PlantillaPanel from "@/components/templates/PlantillaPanel";

export const metadata = {
  title: "Agregar producto - Pipo",
};

export default function Pagina() {
  return (
    <PlantillaPanel>
      <NuevoProducto />
    </PlantillaPanel>
  );
}
