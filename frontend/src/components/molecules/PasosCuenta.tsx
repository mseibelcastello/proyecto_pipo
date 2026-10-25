import styles from "@/styles/molecules/PasosCuenta.module.css";

const PASOS = [
  { titulo: "Pedís tu cuenta", detalle: "Elegís usuario, mail y contraseña." },
  { titulo: "Confirmás tu mail", detalle: "Tocás el link que te mandamos." },
  { titulo: "Un administrador te acepta", detalle: "Cuando lo haga, ya podés entrar." },
];

type Props = {
  actual: 1 | 2 | 3; // el paso en el que está la persona: los anteriores se ven hechos y los siguientes pendientes
};

// Los tres pasos para tener una cuenta, con el actual resaltado. Así se ve qué hizo y qué falta.
export default function PasosCuenta({ actual }: Props) {
  return (
    <ol className={styles.pasos} aria-label="Pasos para tener una cuenta">
      {PASOS.map((paso, i) => {
        const numero = i + 1;
        const estado = numero < actual ? "hecho" : numero === actual ? "actual" : "pendiente";
        return (
          <li key={paso.titulo} className={`${styles.paso} ${styles[estado]}`} aria-current={estado === "actual" ? "step" : undefined}>
            <span className={styles.marca} aria-hidden="true">
              {estado === "hecho" ? "✓" : numero}
            </span>
            <span className={styles.textos}>
              <span className={styles.titulo}>
                {paso.titulo}
                {estado === "hecho" && <span className={styles.oculto}> (hecho)</span>}
              </span>
              {estado === "actual" && <span className={styles.detalle}>{paso.detalle}</span>}
            </span>
          </li>
        );
      })}
    </ol>
  );
}
