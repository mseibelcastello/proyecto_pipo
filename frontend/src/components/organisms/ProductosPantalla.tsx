import { getProductos } from "@/services/servidor";
import PanelProductos from "./PanelProductos";

// Trae los productos en el servidor y arma la pantalla de productos.
export default async function ProductosPantalla() {
  return <PanelProductos productos={await getProductos()} />;
}
