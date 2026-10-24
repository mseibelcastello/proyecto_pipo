import ListaProductos from "@/components/organisms/ListaProductos";
import PlantillaPanel from "@/components/templates/PlantillaPanel";

export const metadata = {
  title: "Editar producto - Pipo",
};

export default function Pagina() {
  return (
    <PlantillaPanel>
      <ListaProductos accion="editar" />
    </PlantillaPanel>
  );
}
