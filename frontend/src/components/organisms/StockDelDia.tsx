import { formatearFecha } from "@/lib/formato";
import { getStock } from "@/services/servidor";
import TableroStock from "./TableroStock";

// Trae el stock de hoy en el servidor y arma el tablero.
export default async function StockDelDia() {
  const stock = await getStock();

  return <TableroStock stock={stock} fecha={stock[0] ? formatearFecha(stock[0].fecha) : ""} />;
}
