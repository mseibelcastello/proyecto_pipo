"use client";

import Aviso from "@/components/atoms/Aviso";
import BarraCarga from "@/components/atoms/BarraCarga";
import Boton from "@/components/atoms/Boton";
import TextoVacio from "@/components/atoms/TextoVacio";
import FilaStock from "@/components/molecules/FilaStock";
import Tarjeta from "@/components/molecules/Tarjeta";
import { useStock } from "@/hooks/useStock";
import styles from "@/styles/organisms/StockDelDia.module.css";
import type { TipoProducto } from "@/types/producto";

const GRUPOS: { tipo: TipoProducto; titulo: string }[] = [
  { tipo: "PIZZA", titulo: "Pizzas" },
  { tipo: "EMPANADA", titulo: "Empanadas (una por relleno)" },
];

// Carga del stock de hoy: una cantidad por producto. Los pedidos van restando de acá.
export default function StockDelDia() {
  const { estado, fecha, items, cantidades, ocupado, mensaje, cambiar, guardar, copiarAyer } = useStock();

  return (
    <Tarjeta titulo="Stock de hoy" subtitulo={fecha || undefined}>
      {estado === "cargando" && <BarraCarga descripcion="Cargando el stock" />}
      {estado === "error" && (
        <Aviso variante="error">
          No se pudo cargar el stock. Revisá que el backend esté corriendo e intentá de nuevo.
        </Aviso>
      )}
      {estado === "listo" && items.length === 0 && (
        <TextoVacio>Todavía no hay productos. Agregá alguno desde Productos para cargar su stock.</TextoVacio>
      )}

      {estado === "listo" && items.length > 0 && (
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
      )}

      <div className={styles.volver}>
        <Boton href="/" variante="secundario" grande>
          Volver al panel
        </Boton>
      </div>
    </Tarjeta>
  );
}
