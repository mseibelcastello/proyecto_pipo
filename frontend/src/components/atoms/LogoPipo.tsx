import styles from "@/styles/atoms/LogoPipo.module.css";

type Props = {
  tamano?: number; // ancho y alto en píxeles
};

// Marca de Pipo: una pizza vista desde arriba (borde, salsa y tres ingredientes). Es decorativa.
export default function LogoPipo({ tamano = 32 }: Props) {
  return (
    <svg className={styles.logo} width={tamano} height={tamano} viewBox="0 0 32 32" aria-hidden="true">
      <circle className={styles.borde} cx="16" cy="16" r="15" />
      <circle className={styles.salsa} cx="16" cy="16" r="12" />
      <circle className={styles.ingrediente} cx="12" cy="13" r="2.2" />
      <circle className={styles.ingrediente} cx="20.5" cy="12" r="1.8" />
      <circle className={styles.ingrediente} cx="17" cy="20.5" r="2.4" />
    </svg>
  );
}
