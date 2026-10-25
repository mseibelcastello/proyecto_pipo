"use client";

import Aviso from "@/components/atoms/Aviso";
import Boton from "@/components/atoms/Boton";
import FilaStock from "@/components/molecules/FilaStock";
import { useStock } from "@/hooks/useStock";
import styles from "@/styles/organisms/StockDelDia.module.css";
import type { TipoProducto } from "@/types/producto";
import type { StockItem } from "@/types/stock";

const GRUPOS: { tipo: TipoProducto; titulo: string }[] = [
  { tipo: "PIZZA", titulo: "Pizzas" },
  { tipo: "EMPANADA", titulo: "Empanadas (una por relleno)" },
];

// Las cantidades de hoy, una por producto, para corregirlas y guardarlas. Los pedidos van restando de acá.
export default function EditorStock({ stock }: { stock: StockItem[] }) {
  const { items, cantidades, ocupado, mensaje, cambiar, guardar, copiarAyer } = useStock(stock);

  return (
    <>
      {GRUPOS.map(({ tipo, titulo }) => {
        const delGrupo = items.filter((item) => item.tipo === tipo);
        if (delGrupo.length === 0) {
          return null;
        }
        return (
          <section key={tipo} className={styles.grupo}>
            <h3 className={styles.titulo}>{titulo}</h3>
            <ul className={styles.lista}>
              {delGrupo.map((item) => (
                <FilaStock
                  key={item.productoId}
                  item={item}
                  cantidad={cantidades[item.productoId] ?? 0}
                  onCambio={cambiar}
                />
              ))}
            </ul>
          </section>
        );
      })}

      {mensaje && (
        <div className={styles.mensaje}>
          <Aviso variante={mensaje.variante}>{mensaje.texto}</Aviso>
        </div>
      )}

      <div className={styles.botones}>
        <Boton grande onClick={guardar} disabled={ocupado}>
          {ocupado ? "Guardando..." : "Guardar stock"}
        </Boton>
        <Boton variante="secundario" grande onClick={copiarAyer} disabled={ocupado}>
          Copiar el de ayer
        </Boton>
      </div>
    </>
  );
}
