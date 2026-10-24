import styles from "@/styles/molecules/TarjetaDato.module.css";

type Props = {
  etiqueta: string;
  valor: string | number;
  color?: "tinta" | "tomate" | "corteza" | "albahaca"; // color de la cifra
};

// Una cifra grande con su nombre, para los paneles de resumen.
export default function TarjetaDato({ etiqueta, valor, color = "tinta" }: Props) {
  return (
    <div className={styles.dato}>
      <span className={styles.etiqueta}>{etiqueta}</span>
      <strong className={`${styles.valor} ${styles[color]}`}>{valor}</strong>
    </div>
  );
}
