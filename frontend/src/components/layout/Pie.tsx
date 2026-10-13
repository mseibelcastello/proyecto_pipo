import FranjaCuadros from "@/components/ui/FranjaCuadros";
import styles from "@/styles/layout/Pie.module.css";

export default function Pie() {
  return (
    <footer className={styles.pie}>
      <FranjaCuadros />
      <div className={styles.contenido}>
        <strong className={styles.nombre}>Pipo</strong>
        <span>Gestión de pedidos y productos</span>
      </div>
    </footer>
  );
}
