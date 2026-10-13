import type { ReactNode } from "react";
import Icono from "./Icono";

type Props = {
  variante: "error" | "ok";
  // Cómo lo anuncian los lectores de pantalla. Por defecto: "alert" para errores y "status" para el resto.
  rol?: "alert" | "status";
  children: ReactNode;
};

export default function Aviso({ variante, rol, children }: Props) {
  const esError = variante === "error";

  return (
    <p className={`aviso aviso--${variante}`} role={rol ?? (esError ? "alert" : "status")}>
      <Icono nombre={esError ? "error_outline" : "check_circle"} />
      {children}
    </p>
  );
}
