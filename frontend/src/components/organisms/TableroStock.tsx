"use client";

import { useState } from "react";
import Aviso from "@/components/atoms/Aviso";
import Boton from "@/components/atoms/Boton";
import TextoVacio from "@/components/atoms/TextoVacio";
import Tarjeta from "@/components/molecules/Tarjeta";
import TarjetaDato from "@/components/molecules/TarjetaDato";
import TarjetaStock from "@/components/molecules/TarjetaStock";
import { useStock } from "@/hooks/useStock";
import { totalDe } from "@/lib/stock";
import styles from "@/styles/organisms/TableroStock.module.css";
import type { TipoProducto } from "@/types/producto";
import PanelDeStock from "./PanelDeStock";

const GRUPOS: { tipo: TipoProducto; titulo: string }[] = [
  { tipo: "PIZZA", titulo: "Pizzas" },
  { tipo: "EMPANADA", titulo: "Empanadas" },
];

type Props = {
  stock: Parameters<typeof useStock>[0];
  fecha: string; // el día del stock, ya formateado
};

// El stock de hoy como tablero: una tarjeta por producto con lo que queda, y un panel lateral para cargar cada uno.
// Cada producto se guarda solo en cuanto se toca "Guardar"; no hay un botón de guardar para toda la pantalla.
export default function TableroStock({ stock, fecha }: Props) {
  const { items, ocupado, mensaje, cargar, copiarAyer, limpiarMensaje } = useStock(stock);
  const [abierto, setAbierto] = useState<number | null>(null);
  const [confirmandoCopia, setConfirmandoCopia] = useState(false);

  // Las pizzas primero y después las empanadas, en el mismo orden en que se ven: el "siguiente" sigue ese orden.
  const ordenados = GRUPOS.flatMap(({ tipo }) => items.filter((item) => item.tipo === tipo));
  const posicion = ordenados.findIndex((item) => item.productoId === abierto);
  const elegido = posicion >= 0 ? ordenados[posicion] : undefined;
  const hayCargado = items.some((item) => item.cantidadInicial > 0);

  function abrir(productoId: number | null) {
    limpiarMensaje();
    setAbierto(productoId);
  }

  async function hacerCopia() {
    setConfirmandoCopia(false);
    await copiarAyer();
  }

  if (items.length === 0) {
    return (
      <Tarjeta titulo="Stock de hoy" subtitulo={fecha}>
        <TextoVacio>Todavía no hay productos. Agregá alguno desde Productos para cargar su stock.</TextoVacio>
      </Tarjeta>
    );
  }

  return (
    <Tarjeta
      titulo="Stock de hoy"
      subtitulo={fecha}
      acciones={
        hayCargado && !confirmandoCopia ? (
          <Boton variante="secundario" chico onClick={() => setConfirmandoCopia(true)}>
            Copiar el de ayer
          </Boton>
        ) : undefined
      }
    >
      {confirmandoCopia && (
        <div className={styles.confirmacion}>
          <span>Esto reemplaza lo que cargaste hoy por lo del último día cargado.</span>
          <Boton variante="peligro" chico disabled={ocupado} onClick={hacerCopia}>
            Sí, copiar
          </Boton>
          <Boton variante="secundario" chico onClick={() => setConfirmandoCopia(false)}>
            No
          </Boton>
        </div>
      )}

      {mensaje && !elegido && (
        <div className={styles.aviso}>
          <Aviso variante={mensaje.variante}>{mensaje.texto}</Aviso>
        </div>
      )}

      {hayCargado ? (
        <div className={styles.resumen}>
          {GRUPOS.map(({ tipo, titulo }) => {
            const total = totalDe(items, tipo);
            return (
              <TarjetaDato
                key={tipo}
                etiqueta={`${titulo} que quedan`}
                valor={total.cargado === 0 ? "—" : `${total.quedan} de ${total.cargado}`}
                color={tipo === "PIZZA" ? "tomate" : "corteza"}
              />
            );
          })}
        </div>
      ) : (
        <div className={styles.vacio}>
          <p className={styles.vacioTitulo}>Todavía no cargaste el stock de hoy</p>
          <p className={styles.vacioTexto}>
            Si hoy hacés lo mismo que ayer, copialo y después corregí lo que haga falta. Si no, tocá cada producto para
            cargarlo.
          </p>
          <Boton grande disabled={ocupado} onClick={copiarAyer}>
            {ocupado ? "Copiando..." : "Copiar el de ayer"}
          </Boton>
        </div>
      )}

      {GRUPOS.map(({ tipo, titulo }) => {
        const delGrupo = items.filter((item) => item.tipo === tipo);
        if (delGrupo.length === 0) {
          return null;
        }
        return (
          <section key={tipo} className={styles.grupo} aria-label={titulo}>
            <h3 className={styles.titulo}>{titulo}</h3>
            <div className={styles.tarjetas}>
              {delGrupo.map((item) => (
                <TarjetaStock
                  key={item.productoId}
                  item={item}
                  activa={item.productoId === abierto}
                  onElegir={() => abrir(item.productoId)}
                />
              ))}
            </div>
          </section>
        );
      })}

      {elegido && (
        <PanelDeStock
          item={elegido}
          siguiente={ordenados[posicion + 1]}
          ocupado={ocupado}
          error={mensaje?.variante === "error" ? mensaje.texto : undefined}
          onCargar={(productoId, cantidad) => cargar(productoId, cantidad)}
          onSeguir={(productoId) => abrir(productoId)}
          onCerrar={() => abrir(null)}
        />
      )}
    </Tarjeta>
  );
}
