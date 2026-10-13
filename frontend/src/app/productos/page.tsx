import Pagina from "@/components/layout/Pagina";
import SeccionProductos from "@/components/productos/SeccionProductos";

export const metadata = {
  title: "Productos - Pipo",
};

export default function Productos() {
  return (
    <Pagina>
      <SeccionProductos />
    </Pagina>
  );
}
