import { puedeGestionarUsuarios } from "@/lib/permisos";
import type { Rol } from "@/types/usuario";

export type NombreIcono = "inicio" | "productos" | "stock" | "usuarios";

export type OpcionNavegacion = {
  href: string;
  etiqueta: string;
  icono: NombreIcono;
};

// Las pantallas a las que puede ir cada rol. Cada pantalla nueva suma una opción acá.
export function opcionesDeNavegacion(rol: Rol): OpcionNavegacion[] {
  return [
    { href: "/", etiqueta: "Inicio", icono: "inicio" as const },
    { href: "/productos", etiqueta: "Productos", icono: "productos" as const },
    { href: "/stock", etiqueta: "Stock", icono: "stock" as const },
    ...(puedeGestionarUsuarios(rol)
      ? [{ href: "/usuarios", etiqueta: "Usuarios", icono: "usuarios" as const }]
      : []),
  ];
}

// La opción está activa en su pantalla y en las de adentro (por ejemplo /usuarios/algo pertenece a /usuarios).
export function esActiva(href: string, ruta: string): boolean {
  return href === "/" ? ruta === "/" : ruta === href || ruta.startsWith(`${href}/`);
}
