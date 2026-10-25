import FranjaCuadros from "@/components/atoms/FranjaCuadros";
import LogoPipo from "@/components/atoms/LogoPipo";
import styles from "@/styles/molecules/Pie.module.css";

// Parte de abajo de todas las pantallas: una tarjeta centrada, con la franja de cuadros en el borde superior.
export default function Pie() {
  return (
    <footer className={styles.pie}>
      <div className={styles.franja}>
        <FranjaCuadros />
      </div>
      <div className={styles.contenido}>
        <span className={styles.marca}>
          <LogoPipo tamano={20} />
          <strong className={styles.nombre}>Pipo</strong>
        </span>
        <span>Gestión de productos de la fábrica</span>
      </div>
    </footer>
  );
}
