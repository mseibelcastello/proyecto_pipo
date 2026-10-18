"use client";

import Boton from "@/components/atoms/Boton";
import Tarjeta from "@/components/molecules/Tarjeta";
import styles from "@/styles/organisms/AccionProducto.module.css";
import FormularioProducto from "./FormularioProducto";

// Alta: el formulario queda listo para cargar otro producto después de guardar.
export default function NuevoProducto() {
  return (
    <Tarjeta titulo="Agregar producto">
      <FormularioProducto onGuardado={() => undefined} />
      <div className={styles.volver}>
        <Boton href="/productos" variante="secundario" grande>
          Volver
        </Boton>
      </div>
    </Tarjeta>
  );
}
