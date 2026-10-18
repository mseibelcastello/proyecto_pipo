import Boton from "@/components/atoms/Boton";
import TextoVacio from "@/components/atoms/TextoVacio";
import ChipTipo from "@/components/molecules/ChipTipo";
import Tarjeta from "@/components/molecules/Tarjeta";
import { formatearPrecio } from "@/lib/formato";
import styles from "@/styles/organisms/UltimosProductos.module.css";
import type { Producto } from "@/types/producto";

type Props = {
  productos: Producto[];
};

// Los productos cargados más recientemente, con un acceso a la lista completa.
export default function UltimosProductos({ productos }: Props) {
  return (
    <Tarjeta
      titulo="Últimos productos"
      acciones={
        <Boton href="/productos/lista" variante="secundario" chico>
          Ver todos
        </Boton>
      }
    >
      {productos.length === 0 ? (
        <TextoVacio>Todavía no hay productos. Cargá el primero desde Productos.</TextoVacio>
      ) : (
        <ul className={styles.lista}>
          {productos.map((producto) => (
            <li key={producto.id} className={styles.fila}>
              <span className={styles.nombre}>{producto.nombre}</span>
              <ChipTipo tipo={producto.tipo} />
              <span className={styles.precio}>{formatearPrecio(producto.precio)}</span>
            </li>
          ))}
        </ul>
      )}
    </Tarjeta>
  );
}
