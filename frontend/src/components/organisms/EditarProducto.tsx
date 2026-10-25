import Aviso from "@/components/atoms/Aviso";
import Tarjeta from "@/components/molecules/Tarjeta";
import { getProductos } from "@/services/servidor";
import EdicionProducto from "./EdicionProducto";

// Edición de un producto: busca el producto en el servidor y le da el formulario.
export default async function EditarProducto({ id }: { id: number }) {
  const producto = (await getProductos()).find((p) => p.id === id);

  return (
    <Tarjeta titulo="Editar producto" subtitulo={producto?.nombre} destacada>
      {producto ? <EdicionProducto producto={producto} /> : <Aviso variante="error">Ese producto ya no existe.</Aviso>}
    </Tarjeta>
  );
}
