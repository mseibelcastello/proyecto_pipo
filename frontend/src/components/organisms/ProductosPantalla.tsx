import { getProductos, getStock } from "@/services/servidor";
import PanelProductos from "./PanelProductos";

// Trae los productos y el stock de hoy en el servidor y arma la pantalla de productos.
export default async function ProductosPantalla() {
  const [productos, stock] = await Promise.all([getProductos(), getStock()]);

  return <PanelProductos productos={productos} stock={stock} />;
}
