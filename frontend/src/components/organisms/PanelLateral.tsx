"use client";

import { useEffect, useRef, useState, type ReactNode } from "react";
import FranjaCuadros from "@/components/atoms/FranjaCuadros";
import styles from "@/styles/organisms/PanelLateral.module.css";

type Props = {
  etiqueta?: ReactNode; // lo que va arriba del título: un chip, un "Nuevo"...
  titulo: string;
  subtitulo?: ReactNode; // debajo del título (un precio, un estado)
  onCerrar: () => void;
  // El contenido recibe la función para cerrar el panel con su animación (por ejemplo, después de guardar).
  children: (cerrar: () => void) => ReactNode;
};

const DURACION_SALIDA_MS = 180;

// Panel que se desliza desde la derecha, con un título y un contenido. Lo usan Productos y Stock.
// Es un <dialog> modal: el navegador ya se ocupa del fondo oscuro, de la tecla Escape y de que el foco no se
// escape al resto de la página.
export default function PanelLateral({ etiqueta, titulo, subtitulo, onCerrar, children }: Props) {
  const dialogo = useRef<HTMLDialogElement>(null);
  const [saliendo, setSaliendo] = useState(false);

  useEffect(() => {
    const el = dialogo.current;
    if (!el) {
      return;
    }
    // showModal() es lo que lo vuelve modal; el else es por entornos sin soporte (jsdom, en los tests).
    if (typeof el.showModal === "function") {
      if (!el.open) {
        el.showModal();
      }
    } else {
      el.setAttribute("open", "");
    }
    return () => {
      if (el.open && typeof el.close === "function") {
        el.close();
      }
    };
  }, []);

  // Se cierra con una animación corta; si la persona prefiere menos movimiento, al instante.
  function cerrar() {
    const sinAnimacion = window.matchMedia?.("(prefers-reduced-motion: no-preference)").matches !== true;
    if (sinAnimacion) {
      onCerrar();
      return;
    }
    setSaliendo(true);
    window.setTimeout(onCerrar, DURACION_SALIDA_MS);
  }

  return (
    <dialog
      ref={dialogo}
      className={`${styles.dialogo}${saliendo ? ` ${styles.saliendo}` : ""}`}
      aria-labelledby="titulo-panel-lateral"
      onCancel={(evento) => {
        evento.preventDefault(); // Escape: se cierra con la animación, no de golpe
        cerrar();
      }}
      onClick={(evento) => {
        // Un toque en el fondo oscuro llega al <dialog> mismo (el contenido ocupa todo su interior).
        if (evento.target === evento.currentTarget) {
          cerrar();
        }
      }}
    >
      <div className={styles.hoja}>
        <FranjaCuadros />

        <header className={styles.cabecera}>
          <div className={styles.titulos}>
            {etiqueta}
            <h2 id="titulo-panel-lateral" className={styles.titulo}>
              {titulo}
            </h2>
            {subtitulo}
          </div>
          <button type="button" className={styles.cerrar} onClick={cerrar} aria-label="Cerrar">
            <span aria-hidden="true">×</span>
          </button>
        </header>

        <div className={styles.cuerpo}>{children(cerrar)}</div>
      </div>
    </dialog>
  );
}
