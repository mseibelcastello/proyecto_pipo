import Entrada from "@/components/atoms/Entrada";
import Etiqueta from "@/components/atoms/Etiqueta";
import TextoError from "@/components/atoms/TextoError";
import styles from "@/styles/molecules/Campo.module.css";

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

// Campo de texto completo: etiqueta, entrada y mensaje de error.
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
      <Etiqueta htmlFor={id}>{etiqueta}</Etiqueta>
      <Entrada
        id={id}
        type={tipo}
        step={paso}
        autoComplete={autoComplete}
        maxLength={maxLength}
        required={requerido}
        value={valor}
        onChange={(e) => onCambio(e.target.value)}
        invalido={Boolean(error)}
        aria-describedby={error ? `${id}-error` : undefined}
      />
      {error && <TextoError id={`${id}-error`}>{error}</TextoError>}
    </div>
  );
}
