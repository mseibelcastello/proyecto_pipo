import ItemMenu from "@/components/atoms/ItemMenu";
import MenuHamburguesa from "@/components/molecules/MenuHamburguesa";

// Menú de la cabecera, a la izquierda. Cada pantalla nueva suma una opción acá.
export default function MenuNavegacion() {
  return (
    <MenuHamburguesa etiqueta="Menú de navegación" lado="izquierda">
      <ItemMenu href="/">Inicio</ItemMenu>
      <ItemMenu href="/productos">Productos</ItemMenu>
      <ItemMenu href="/stock">Stock</ItemMenu>
    </MenuHamburguesa>
  );
}
