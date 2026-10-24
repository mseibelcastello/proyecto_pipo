import styles from "@/styles/atoms/BarraCarga.module.css";

// Barra de progreso nativa del navegador, sin valor: indica "cargando".
export default function BarraCarga({ descripcion }: { descripcion: string }) {
  return <progress className={styles.barra} aria-label={descripcion} />;
}
