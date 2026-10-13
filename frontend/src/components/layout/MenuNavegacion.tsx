import ItemMenu from "@/components/ui/ItemMenu";
import MenuHamburguesa from "@/components/ui/MenuHamburguesa";

// Menú de la cabecera, a la izquierda. Cada pantalla nueva suma una opción acá.
export default function MenuNavegacion() {
  return (
    <MenuHamburguesa etiqueta="Menú de navegación" lado="izquierda">
      <ItemMenu href="/">Inicio</ItemMenu>
      <ItemMenu href="/productos">Productos</ItemMenu>
    </MenuHamburguesa>
  );
}
