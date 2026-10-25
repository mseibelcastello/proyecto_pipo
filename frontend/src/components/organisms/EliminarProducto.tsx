import Aviso from "@/components/atoms/Aviso";
import Tarjeta from "@/components/molecules/Tarjeta";
import { getProductos } from "@/services/servidor";
import ConfirmarEliminacion from "./ConfirmarEliminacion";

// Confirmación para eliminar un producto: busca el producto en el servidor y pide confirmar.
export default async function EliminarProducto({ id }: { id: number }) {
  const producto = (await getProductos()).find((p) => p.id === id);

  return (
    <Tarjeta titulo="Eliminar producto" subtitulo={producto?.nombre}>
      {producto ? <ConfirmarEliminacion id={id} /> : <Aviso variante="error">Ese producto ya no existe.</Aviso>}
    </Tarjeta>
  );
}
