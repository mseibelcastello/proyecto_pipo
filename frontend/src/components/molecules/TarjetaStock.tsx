import { estadoDe, type EstadoStock } from "@/lib/stock";
import styles from "@/styles/molecules/TarjetaStock.module.css";
import type { StockItem } from "@/types/stock";

const TEXTO: Record<EstadoStock, string> = {
  sinCargar: "",
  agotado: "Agotado",
  poco: "Queda poco",
  bien: "",
};

type Props = {
  item: StockItem;
  activa: boolean; // es el producto que está abierto en el panel lateral
  onElegir: () => void;
};

// Un producto del día como recuadro grande: cuánto queda, de cuánto se cargó, y una barra que se vacía con las ventas.
// Los colores avisan de un vistazo: verde bien, amarillo queda poco, rojo agotado, gris sin cargar.
export default function TarjetaStock({ item, activa, onElegir }: Props) {
  const estado = estadoDe(item);

  return (
    <button
      type="button"
      className={`${styles.tarjeta} ${styles[estado]}${activa ? ` ${styles.activa}` : ""}`}
      onClick={onElegir}
      aria-haspopup="dialog"
    >
      <span className={styles.nombre}>{item.nombre}</span>

      {estado === "sinCargar" ? (
        <span className={styles.vacio}>Tocá para cargar</span>
      ) : (
        <>
          <span className={styles.cantidad}>
            <strong className={styles.numero}>{item.cantidadDisponible}</strong>
            <span className={styles.de}>quedan de {item.cantidadInicial}</span>
          </span>
          {/* <progress> y no un estilo en línea con el ancho: la CSP no deja estilos en línea. Además lo anuncian los lectores de pantalla. */}
          <progress
            className={styles.barra}
            value={item.cantidadDisponible}
            max={item.cantidadInicial}
            aria-label={`Quedan ${item.cantidadDisponible} de ${item.cantidadInicial} ${item.nombre}`}
          />
        </>
      )}

      {TEXTO[estado] && <span className={styles.estado}>{TEXTO[estado]}</span>}
    </button>
  );
}
