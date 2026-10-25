import Etiqueta from "@/components/atoms/Etiqueta";
import Selector, { type OpcionSelector } from "@/components/atoms/Selector";
import TextoError from "@/components/atoms/TextoError";
import styles from "@/styles/molecules/Campo.module.css";

type Props<T extends string> = {
  id: string;
  etiqueta: string;
  valor: T;
  opciones: OpcionSelector<T>[];
  onCambio: (valor: T) => void;
  error?: string;
};

// Lista desplegable completa: etiqueta, selector y mensaje de error.
export default function CampoSelect<T extends string>({ id, etiqueta, valor, opciones, onCambio, error }: Props<T>) {
  return (
    <div className={styles.campo}>
      <Etiqueta htmlFor={id}>{etiqueta}</Etiqueta>
      <Selector
        id={id}
        valor={valor}
        opciones={opciones}
        onCambio={onCambio}
        invalido={Boolean(error)}
        aria-describedby={error ? `${id}-error` : undefined}
      />
      {error && <TextoError id={`${id}-error`}>{error}</TextoError>}
    </div>
  );
}
