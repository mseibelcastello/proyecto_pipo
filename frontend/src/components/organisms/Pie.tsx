import FranjaCuadros from "@/components/atoms/FranjaCuadros";
import styles from "@/styles/organisms/Pie.module.css";

// Parte de abajo de todas las pantallas, con la franja de cuadros arriba.
export default function Pie() {
  return (
    <footer className={styles.pie}>
      <FranjaCuadros />
      <div className={styles.contenido}>
        <strong className={styles.nombre}>Pipo</strong>
        <span>Gestión de productos de la fábrica</span>
      </div>
    </footer>
  );
}
