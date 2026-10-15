import PlantillaPanel from "@/components/templates/PlantillaPanel";
import SeccionProductos from "@/components/organisms/SeccionProductos";

export const metadata = {
  title: "Productos - Pipo",
};

export default function Productos() {
  return (
    <PlantillaPanel>
      <SeccionProductos />
    </PlantillaPanel>
  );
}
