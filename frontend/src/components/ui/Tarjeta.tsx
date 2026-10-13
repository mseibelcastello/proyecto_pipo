import type { ReactNode } from "react";
import styles from "@/styles/ui/Tarjeta.module.css";

type Props = {
  titulo: ReactNode;
  subtitulo?: string;
  acciones?: ReactNode; // botones junto al título
  destacada?: boolean; // para indicar que se está editando
  children: ReactNode;
};

export default function Tarjeta({ titulo, subtitulo, acciones, destacada = false, children }: Props) {
  return (
    <section className={`${styles.tarjeta}${destacada ? ` ${styles.destacada}` : ""}`}>
      <div className={styles.encabezado}>
        <h2 className={styles.titulo}>{titulo}</h2>
        {acciones}
      </div>
      {subtitulo && <p className={styles.subtitulo}>{subtitulo}</p>}
      {children}
    </section>
  );
}
