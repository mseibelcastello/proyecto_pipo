import styles from "@/styles/ui/Campo.module.css";

type Opcion<T extends string> = { valor: T; etiqueta: string };

type Props<T extends string> = {
  id: string;
  etiqueta: string;
  valor: T;
  opciones: Opcion<T>[];
  onCambio: (valor: T) => void;
  error?: string;
};

export default function CampoSelect<T extends string>({
  id,
  etiqueta,
  valor,
  opciones,
  onCambio,
  error,
}: Props<T>) {
  return (
    <div className={styles.campo}>
      <label htmlFor={id} className={styles.etiqueta}>
        {etiqueta}
      </label>
      <select
        id={id}
        className={styles.control}
        value={valor}
        onChange={(e) => onCambio(e.target.value as T)}
        aria-invalid={Boolean(error)}
        aria-describedby={error ? `${id}-error` : undefined}
      >
        {opciones.map((opcion) => (
          <option key={opcion.valor} value={opcion.valor}>
            {opcion.etiqueta}
          </option>
        ))}
      </select>
      {error && (
        <span id={`${id}-error`} className={styles.error}>
          {error}
        </span>
      )}
    </div>
  );
}
