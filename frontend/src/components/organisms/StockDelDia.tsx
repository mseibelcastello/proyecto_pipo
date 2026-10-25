import Boton from "@/components/atoms/Boton";
import TextoVacio from "@/components/atoms/TextoVacio";
import Tarjeta from "@/components/molecules/Tarjeta";
import { formatearFecha } from "@/lib/formato";
import { getStock } from "@/services/servidor";
import styles from "@/styles/organisms/StockDelDia.module.css";
import EditorStock from "./EditorStock";

// Carga del stock de hoy: el servidor trae el estado actual y el editor deja corregirlo.
export default async function StockDelDia() {
  const stock = await getStock();

  return (
    <Tarjeta titulo="Stock de hoy" subtitulo={stock[0] && formatearFecha(stock[0].fecha)}>
      {stock.length === 0 ? (
        <TextoVacio>Todavía no hay productos. Agregá alguno desde Productos para cargar su stock.</TextoVacio>
      ) : (
        <EditorStock stock={stock} />
      )}

      <div className={styles.volver}>
        <Boton href="/" variante="secundario" grande>
          Volver al panel
        </Boton>
      </div>
    </Tarjeta>
  );
}
