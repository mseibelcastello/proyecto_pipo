import styles from "@/styles/ui/Boton.module.css";

export type VarianteBoton = "primario" | "secundario" | "peligro";

type Opciones = {
  variante: VarianteBoton;
  chico?: boolean;
  bloque?: boolean; // ocupa todo el ancho disponible
  extra?: string;
};

// Clases de un botón. Las comparten Boton (un <button>) y BotonEnlace (un enlace), para que se vean igual.
export function clasesBoton({ variante, chico, bloque, extra }: Opciones): string {
  return [styles.boton, styles[variante], chico && styles.chico, bloque && styles.bloque, extra]
    .filter(Boolean)
    .join(" ");
}
