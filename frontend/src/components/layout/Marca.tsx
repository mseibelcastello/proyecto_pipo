import styles from "@/styles/layout/Marca.module.css";

export default function Marca() {
  return (
    <div className={styles.marca}>
      <h1 className={styles.nombre}>Pipo</h1>
      <p className={styles.lema}>Pizzas y empanadas</p>
    </div>
  );
}
