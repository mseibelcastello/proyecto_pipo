import type { ReactNode } from "react";

// Mensaje para cuando no hay nada que mostrar todavía.
export default function Vacio({ children }: { children: ReactNode }) {
  return <p className="vacio">{children}</p>;
}
