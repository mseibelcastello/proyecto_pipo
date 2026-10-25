import ItemMenu from "@/components/atoms/ItemMenu";
import MenuHamburguesa from "@/components/molecules/MenuHamburguesa";
import { puedeGestionarProductos } from "@/lib/permisos";
import type { Rol } from "@/types/usuario";

// Menú de la cabecera, a la izquierda. Cada pantalla nueva suma una opción acá.
export default function MenuNavegacion({ rol }: { rol: Rol }) {
  return (
    <MenuHamburguesa etiqueta="Menú de navegación" lado="izquierda">
      <ItemMenu href="/">Inicio</ItemMenu>
      {puedeGestionarProductos(rol) && <ItemMenu href="/productos">Productos</ItemMenu>}
      <ItemMenu href="/stock">Stock</ItemMenu>
    </MenuHamburguesa>
  );
}
