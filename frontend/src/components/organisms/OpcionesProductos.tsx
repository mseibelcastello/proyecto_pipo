import Tarjeta from "@/components/molecules/Tarjeta";
import Opcion from "@/components/molecules/Opcion";
import styles from "@/styles/organisms/OpcionesProductos.module.css";

// Pantalla de inicio de Productos: una opción por acción, cada una lleva a su pantalla.
export default function OpcionesProductos() {
  return (
    <Tarjeta titulo="¿Qué querés hacer?">
      <div className={styles.opciones}>
        <Opcion href="/productos/lista" titulo="Ver productos" descripcion="La lista completa" />
        <Opcion href="/productos/nuevo" titulo="Agregar producto" descripcion="Cargar uno nuevo" />
        <Opcion href="/productos/editar" titulo="Editar producto" descripcion="Cambiar nombre, precio o tipo" />
        <Opcion
          href="/productos/eliminar"
          titulo="Eliminar producto"
          descripcion="Sacar uno de la lista"
          peligro
        />
      </div>
    </Tarjeta>
  );
}
