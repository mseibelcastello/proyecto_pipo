"use client";

import { useEffect, useId, useRef, useState, type ReactNode } from "react";
import styles from "@/styles/molecules/MenuHamburguesa.module.css";

type Props = {
  etiqueta?: string; // nombre del botón para lectores de pantalla
  lado?: "izquierda" | "derecha"; // de qué borde del botón sale el panel
  children: ReactNode; // contenido del panel desplegable
};

// Botón de tres rayas que abre un panel. Se cierra con Escape, al tocar afuera o al volver a tocar el botón.
export default function MenuHamburguesa({ etiqueta = "Menú", lado = "izquierda", children }: Props) {
  const [abierto, setAbierto] = useState(false);
  const idPanel = useId();
  const raiz = useRef<HTMLDivElement>(null);
  const boton = useRef<HTMLButtonElement>(null);

  useEffect(() => {
    if (!abierto) {
      return;
    }

    function alTocar(evento: PointerEvent) {
      if (!raiz.current?.contains(evento.target as Node)) {
        setAbierto(false);
      }
    }

    function alTeclear(evento: KeyboardEvent) {
      if (evento.key === "Escape") {
        setAbierto(false);
        boton.current?.focus();
      }
    }

    document.addEventListener("pointerdown", alTocar);
    document.addEventListener("keydown", alTeclear);
    return () => {
      document.removeEventListener("pointerdown", alTocar);
      document.removeEventListener("keydown", alTeclear);
    };
  }, [abierto]);

  return (
    <div className={styles.menu} ref={raiz}>
      <button
        ref={boton}
        type="button"
        className={`${styles.boton}${abierto ? ` ${styles.abierto}` : ""}`}
        aria-label={etiqueta}
        aria-expanded={abierto}
        aria-controls={idPanel}
        onClick={() => setAbierto(!abierto)}
      >
        <span className={styles.barra} />
        <span className={styles.barra} />
        <span className={styles.barra} />
      </button>

      {abierto && (
        // Un toque en cualquier opción cierra el panel (también si es la pantalla en la que ya se está).
        <div id={idPanel} className={`${styles.panel} ${styles[lado]}`} onClick={() => setAbierto(false)}>
          {children}
        </div>
      )}
    </div>
  );
}
