"use client";

import { usePathname } from "next/navigation";
import EnlaceNavegacion from "@/components/atoms/EnlaceNavegacion";
import Icono from "@/components/atoms/Icono";
import { esActiva, type OpcionNavegacion } from "@/lib/navegacion";
import styles from "@/styles/organisms/Navegacion.module.css";

// Barra de navegación de la cabecera para pantallas grandes (desde 768px). En el celular se usa el
// menú desplegable de MenuNavegacion.
export default function EnlacesNavegacion({ opciones }: { opciones: OpcionNavegacion[] }) {
  const ruta = usePathname();

  return (
    <nav className={styles.soloGrande} aria-label="Principal">
      {opciones.map((opcion) => (
        <EnlaceNavegacion
          key={opcion.href}
          href={opcion.href}
          activo={esActiva(opcion.href, ruta)}
          icono={<Icono nombre={opcion.icono} tamano={20} />}
        >
          {opcion.etiqueta}
        </EnlaceNavegacion>
      ))}
    </nav>
  );
}
