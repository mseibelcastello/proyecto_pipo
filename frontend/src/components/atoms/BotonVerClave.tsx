import styles from "@/styles/atoms/BotonVerClave.module.css";

type Props = {
  visible: boolean; // true si la contraseña se está mostrando
  onClick: () => void;
};

// Ojito para mostrar u ocultar lo que se escribe en un campo de contraseña.
export default function BotonVerClave({ visible, onClick }: Props) {
  return (
    <button
      type="button"
      className={styles.boton}
      onClick={onClick}
      aria-label={visible ? "Ocultar contraseña" : "Mostrar contraseña"}
      aria-pressed={visible}
    >
      <svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
        <path d="M2 12s3.6-7 10-7 10 7 10 7-3.6 7-10 7S2 12 2 12Z" />
        <circle cx="12" cy="12" r="3" />
        {visible && <path d="M4 4l16 16" />}
      </svg>
    </button>
  );
}
