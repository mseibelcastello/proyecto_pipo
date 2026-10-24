import Boton from "@/components/atoms/Boton";
import Entrada from "@/components/atoms/Entrada";
import styles from "@/styles/molecules/Contador.module.css";

type Props = {
  id: string;
  etiqueta: string; // para lectores de pantalla, por ejemplo el nombre del producto
  valor: number;
  onCambio: (valor: number) => void;
};

// Número con botones − y + grandes, para sumar y restar unidades tocando.
export default function Contador({ id, etiqueta, valor, onCambio }: Props) {
  return (
    <div className={styles.contador}>
      <Boton
        variante="secundario"
        grande
        onClick={() => onCambio(valor - 1)}
        disabled={valor <= 0}
        aria-label={`Una unidad menos de ${etiqueta}`}
      >
        −
      </Boton>
      <Entrada
        id={id}
        className={styles.numero}
        type="number"
        inputMode="numeric"
        min={0}
        value={valor}
        onChange={(e) => onCambio(Number(e.target.value))}
        aria-label={`Cantidad de ${etiqueta}`}
      />
      <Boton
        variante="secundario"
        grande
        onClick={() => onCambio(valor + 1)}
        aria-label={`Una unidad más de ${etiqueta}`}
      >
        +
      </Boton>
    </div>
  );
}
