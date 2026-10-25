"use client";

import { usePathname } from "next/navigation";
import Icono from "@/components/atoms/Icono";
import ItemMenu from "@/components/atoms/ItemMenu";
import MenuHamburguesa from "@/components/molecules/MenuHamburguesa";
import { esActiva, type OpcionNavegacion } from "@/lib/navegacion";
import styles from "@/styles/organisms/Navegacion.module.css";

// Menú desplegable de la cabecera para celulares y tablets chicas. En pantallas grandes se usan
// los enlaces de EnlacesNavegacion, así que este se oculta.
export default function MenuNavegacion({ opciones }: { opciones: OpcionNavegacion[] }) {
  const ruta = usePathname();

  return (
    <div className={styles.soloChico}>
      <MenuHamburguesa etiqueta="Menú de navegación" lado="izquierda">
        {opciones.map((opcion) => (
          <ItemMenu
            key={opcion.href}
            href={opcion.href}
            icono={<Icono nombre={opcion.icono} />}
            activo={esActiva(opcion.href, ruta)}
          >
            {opcion.etiqueta}
          </ItemMenu>
        ))}
      </MenuHamburguesa>
    </div>
  );
}
