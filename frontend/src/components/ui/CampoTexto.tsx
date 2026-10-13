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
    <div className="input-field">
      <input
        id={id}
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
      {/* En Materialize la etiqueta flota sobre el campo cuando tiene la clase "active" */}
      <label htmlFor={id} className={valor ? "active" : ""}>
        {etiqueta}
      </label>
      {error && (
        <span id={`${id}-error`} className="error-campo">
          {error}
        </span>
      )}
    </div>
  );
}
