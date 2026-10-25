import type { ReactNode } from "react";
import Boton from "@/components/atoms/Boton";
import styles from "@/styles/molecules/ConfirmarAccion.module.css";

type Props = {
  pregunta: ReactNode;
  textoSi: string;
  textoNo?: string;
  onSi: () => void;
  onNo: () => void;
  ocupado?: boolean;
  // linea: pregunta y botones chicos en una fila. caja: lo mismo dentro de un recuadro de aviso.
  // apilada: pregunta arriba y dos botones grandes, uno debajo del otro.
  variante?: "linea" | "caja" | "apilada";
};

// La confirmación de una acción que no se puede deshacer: la pregunta y los botones de sí y no.
export default function ConfirmarAccion({
  pregunta,
  textoSi,
  textoNo = "No",
  onSi,
  onNo,
  ocupado = false,
  variante = "linea",
}: Props) {
  const apilada = variante === "apilada";
  const tamano = apilada ? { grande: true, bloque: true } : { chico: true };
  const botones = (
    <>
      <Boton variante="peligro" {...tamano} disabled={ocupado} onClick={onSi}>
        {textoSi}
      </Boton>
      <Boton variante="secundario" {...tamano} disabled={ocupado} onClick={onNo}>
        {textoNo}
      </Boton>
    </>
  );

  if (apilada) {
    return (
      <>
        <p className={styles.pregunta}>{pregunta}</p>
        <div className={styles.dos}>{botones}</div>
      </>
    );
  }

  return (
    <div className={styles[variante]}>
      <span>{pregunta}</span>
      {botones}
    </div>
  );
}
