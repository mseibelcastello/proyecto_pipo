"use client";

import { useState } from "react";
import Aviso from "@/components/atoms/Aviso";
import Boton from "@/components/atoms/Boton";
import ChipTipo from "@/components/molecules/ChipTipo";
import ControlCantidad from "@/components/molecules/ControlCantidad";
import { ATAJOS, estadoDe, vendidoDe } from "@/lib/stock";
import lateral from "@/styles/organisms/PanelLateral.module.css";
import styles from "@/styles/organisms/PanelDeStock.module.css";
import type { StockItem } from "@/types/stock";
import PanelLateral from "./PanelLateral";

type Props = {
  item: StockItem;
  siguiente?: StockItem; // el próximo producto de la lista, para seguir cargando sin cerrar el panel
  ocupado: boolean;
  error?: string; // por qué no se pudo guardar
  onCargar: (productoId: number, cantidad: number) => Promise<boolean>;
  onSeguir: (productoId: number) => void;
  onCerrar: () => void;
};

// El panel lateral de un producto del stock: se escribe cuántas unidades hay hoy y se guarda ese producto solo.
// "Guardar y seguir" pasa al próximo producto sin cerrar el panel: así se carga el día de corrido.
export default function PanelDeStock({ item, siguiente, ocupado, error, onCargar, onSeguir, onCerrar }: Props) {
  const estado = estadoDe(item);
  const subtitulo =
    estado === "sinCargar"
      ? "Todavía no cargaste este producto hoy"
      : `Quedan ${item.cantidadDisponible} de ${item.cantidadInicial}`;

  return (
    <PanelLateral
      etiqueta={<ChipTipo tipo={item.tipo} />}
      titulo={item.nombre}
      subtitulo={<p className={styles.estado}>{subtitulo}</p>}
      onCerrar={onCerrar}
    >
      {(cerrar) => (
        // key: al pasar al próximo producto, el formulario arranca de cero con los datos de ese.
        <FormularioStock
          key={item.productoId}
          item={item}
          siguiente={siguiente}
          ocupado={ocupado}
          error={error}
          onCargar={onCargar}
          onSeguir={onSeguir}
          cerrar={cerrar}
        />
      )}
    </PanelLateral>
  );
}

type PropsFormulario = Omit<Props, "onCerrar"> & { cerrar: () => void };

function FormularioStock({ item, siguiente, ocupado, error, onCargar, onSeguir, cerrar }: PropsFormulario) {
  const vendido = vendidoDe(item);
  const [cantidad, setCantidad] = useState(item.cantidadInicial);
  const quedarian = cantidad - vendido;

  async function guardar(evento: React.FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    if (await onCargar(item.productoId, cantidad)) {
      cerrar();
    }
  }

  async function guardarYSeguir() {
    if (siguiente && (await onCargar(item.productoId, cantidad))) {
      onSeguir(siguiente.productoId);
    }
  }

  // Sin unidades que vender: lo cargado queda igual a lo vendido, así el contador llega a cero.
  async function marcarAgotado() {
    if (await onCargar(item.productoId, vendido)) {
      cerrar();
    }
  }

  return (
    <form onSubmit={guardar}>
      <p className={lateral.seccion}>Cantidad que hay hoy</p>

      <ControlCantidad
        id={`stock-${item.productoId}`}
        etiqueta={item.nombre}
        valor={cantidad}
        onCambio={setCantidad}
        minimo={vendido}
        atajos={ATAJOS[item.tipo]}
      />

      <p className={styles.resumen} aria-live="polite">
        {vendido > 0 && <>Ya se vendieron {vendido}. </>}
        Con esto van a quedar <strong>{quedarian}</strong>.
      </p>

      {error && (
        <div className={styles.error}>
          <Aviso variante="error">{error}</Aviso>
        </div>
      )}

      <div className={styles.acciones}>
        <Boton type="submit" grande bloque disabled={ocupado}>
          {ocupado ? "Guardando..." : "Guardar"}
        </Boton>
        {siguiente && (
          <Boton variante="secundario" grande bloque disabled={ocupado} onClick={guardarYSeguir}>
            Guardar y seguir con {siguiente.nombre}
          </Boton>
        )}
        {item.cantidadDisponible > 0 && (
          <Boton variante="secundario" grande bloque disabled={ocupado} onClick={marcarAgotado}>
            Marcar agotado
          </Boton>
        )}
      </div>
    </form>
  );
}
