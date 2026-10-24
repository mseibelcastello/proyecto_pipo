import ListaProductos from "@/components/organisms/ListaProductos";
import PlantillaPanel from "@/components/templates/PlantillaPanel";

export const metadata = {
  title: "Productos - Pipo",
};

export default function Pagina() {
  return (
    <PlantillaPanel>
      <ListaProductos />
    </PlantillaPanel>
  );
}
