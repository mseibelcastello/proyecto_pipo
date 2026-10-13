import BotonEnlace from "@/components/ui/BotonEnlace";
import Tarjeta from "@/components/ui/Tarjeta";
import Vacio from "@/components/ui/Vacio";
import ChipTipo from "@/components/productos/ChipTipo";
import { formatearPrecio } from "@/lib/formato";
import styles from "@/styles/dashboard/UltimosProductos.module.css";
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
        <BotonEnlace href="/productos" chico>
          Ver todos
        </BotonEnlace>
      }
    >
      {productos.length === 0 ? (
        <Vacio>Todavía no hay productos. Cargá el primero desde Productos.</Vacio>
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
