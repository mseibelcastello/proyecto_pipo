import styles from "@/styles/ui/Campo.module.css";

type Props = {
  id: string;
  etiqueta: string;
  valor: string;
  onCambio: (valor: string) => void;
  tipo?: "text" | "number" | "password";
  paso?: string; // para campos numéricos
  error?: string;
  autoComplete?: string;
  maxLength?: number;
  requerido?: boolean;
};

export default function CampoTexto({
  id,
  etiqueta,
  valor,
  onCambio,
  tipo = "text",
  paso,
  error,
  autoComplete,
  maxLength,
  requerido,
}: Props) {
  return (
    <div className={styles.campo}>
      <label htmlFor={id} className={styles.etiqueta}>
        {etiqueta}
      </label>
      <input
        id={id}
        className={styles.control}
        type={tipo}
        step={paso}
        autoComplete={autoComplete}
        maxLength={maxLength}
        required={requerido}
        value={valor}
        onChange={(e) => onCambio(e.target.value)}
        aria-invalid={Boolean(error)}
        aria-describedby={error ? `${id}-error` : undefined}
      />
      {error && (
        <span id={`${id}-error`} className={styles.error}>
          {error}
        </span>
      )}
    </div>
  );
}
