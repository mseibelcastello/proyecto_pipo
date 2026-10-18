import Link from "next/link";
import styles from "@/styles/molecules/Opcion.module.css";

type Props = {
  href: string;
  titulo: string;
  descripcion: string;
  peligro?: boolean; // para acciones que borran
};

// Opción grande y simple: al tocarla se va directo a la acción.
export default function Opcion({ href, titulo, descripcion, peligro = false }: Props) {
  return (
    <Link href={href} className={`${styles.opcion}${peligro ? ` ${styles.peligro}` : ""}`}>
      <span className={styles.textos}>
        <span className={styles.titulo}>{titulo}</span>
        <span className={styles.descripcion}>{descripcion}</span>
      </span>
      <span className={styles.flecha} aria-hidden="true">
        ›
      </span>
    </Link>
  );
}
