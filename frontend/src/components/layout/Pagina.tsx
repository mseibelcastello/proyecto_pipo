import type { ReactNode } from "react";
import BotonSesion from "@/components/auth/BotonSesion";
import Cabecera from "./Cabecera";
import MenuNavegacion from "./MenuNavegacion";

// Estructura de las pantallas que requieren sesión: cabecera con menú y botón de sesión, y el contenido.
export default function Pagina({ children }: { children: ReactNode }) {
  return (
    <>
      <Cabecera menu={<MenuNavegacion />}>
        <BotonSesion />
      </Cabecera>
      <main>{children}</main>
    </>
  );
}
