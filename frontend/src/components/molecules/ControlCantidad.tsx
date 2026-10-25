import Boton from "@/components/atoms/Boton";
import { aCantidad, MAXIMO_STOCK } from "@/lib/stock";
import styles from "@/styles/molecules/ControlCantidad.module.css";

type Props = {
  id: string;
  etiqueta: string; // para lectores de pantalla, por ejemplo el nombre del producto
  valor: number;
  onCambio: (valor: number) => void;
  minimo?: number; // no deja bajar de acá (por ejemplo, lo que ya se vendió)
  atajos?: number[]; // botones para sumar de a varias unidades
};

// Para cargar una cantidad: un número grande que se escribe (con el teclado numérico del celular) y botones
// para sumar o restar de a una y de a varias. Los atajos sirven para las cantidades grandes, que sería lento
// cargar de a una.
export default function ControlCantidad({ id, etiqueta, valor, onCambio, minimo = 0, atajos = [] }: Props) {
  const poner = (nuevo: number) => onCambio(Math.min(Math.max(nuevo, minimo), MAXIMO_STOCK));

  return (
    <div className={styles.control}>
      <div className={styles.fila}>
        <Boton
          variante="secundario"
          grande
          onClick={() => poner(valor - 1)}
          disabled={valor <= minimo}
          aria-label={`Una unidad menos de ${etiqueta}`}
        >
          −
        </Boton>
        {/* type="text" con teclado numérico: el type="number" trae flechitas diminutas y cambia con la rueda del mouse */}
        <input
          id={id}
          className={styles.numero}
          type="text"
          inputMode="numeric"
          pattern="[0-9]*"
          autoComplete="off"
          value={valor}
          onChange={(e) => poner(aCantidad(e.target.value))}
          onFocus={(e) => e.target.select()}
          aria-label={`Cantidad de ${etiqueta}`}
        />
        <Boton
          variante="secundario"
          grande
          onClick={() => poner(valor + 1)}
          disabled={valor >= MAXIMO_STOCK}
          aria-label={`Una unidad más de ${etiqueta}`}
        >
          +
        </Boton>
      </div>

      {atajos.length > 0 && (
        <div className={styles.atajos} role="group" aria-label="Sumar de a varias">
          {atajos.map((cantidad) => (
            <Boton
              key={cantidad}
              variante="secundario"
              onClick={() => poner(valor + cantidad)}
              aria-label={`Sumar ${cantidad} a ${etiqueta}`}
            >
              +{cantidad}
            </Boton>
          ))}
        </div>
      )}
    </div>
  );
}
