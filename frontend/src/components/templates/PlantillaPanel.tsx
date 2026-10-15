import type { ReactNode } from "react";
import BotonSesion from "@/components/organisms/BotonSesion";
import Cabecera from "@/components/organisms/Cabecera";
import MenuNavegacion from "@/components/organisms/MenuNavegacion";
import Pie from "@/components/organisms/Pie";

// Estructura de las pantallas con sesión: cabecera con menú y botón de sesión, contenido y pie.
export default function PlantillaPanel({ children }: { children: ReactNode }) {
  return (
    <>
      <Cabecera menu={<MenuNavegacion />}>
        <BotonSesion />
      </Cabecera>
      <main>{children}</main>
      <Pie />
    </>
  );
}
