"use client";

import { useState } from "react";
import { crearProducto, ErrorValidacion } from "@/services/api";
import type { Producto, TipoProducto } from "@/types/producto";
import styles from "./FormularioProducto.module.css";

type Props = {
  onCreado: (producto: Producto) => void;
};

export default function FormularioProducto({ onCreado }: Props) {
  const [nombre, setNombre] = useState("");
  const [precio, setPrecio] = useState("");
  const [tipo, setTipo] = useState<TipoProducto>("PIZZA");
  const [errores, setErrores] = useState<Record<string, string>>({});
  const [mensaje, setMensaje] = useState("");
  const [enviando, setEnviando] = useState(false);

  async function enviar(evento: React.FormEvent<HTMLFormElement>) {
    evento.preventDefault(); // evita que el navegador recargue la página
    setErrores({});
    setMensaje("");
    setEnviando(true);

    try {
      const producto = await crearProducto({
        nombre,
        precio: precio === "" ? null : Number(precio),
        tipo,
      });
      onCreado(producto);
      setMensaje(`Producto "${producto.nombre}" creado`);
      setNombre("");
      setPrecio("");
    } catch (error) {
      if (error instanceof ErrorValidacion) {
        setErrores(error.errores);
      } else {
        setMensaje("No se pudo guardar el producto. ¿Está corriendo el backend?");
      }
    } finally {
      setEnviando(false);
    }
  }

  return (
    <form onSubmit={enviar} className={styles.formulario}>
      <label>
        Nombre
        <input value={nombre} onChange={(e) => setNombre(e.target.value)} />
        {errores.nombre && <span className={styles.error}>{errores.nombre}</span>}
      </label>

      <label>
        Precio
        <input
          type="number"
          step="0.01"
          value={precio}
          onChange={(e) => setPrecio(e.target.value)}
        />
        {errores.precio && <span className={styles.error}>{errores.precio}</span>}
      </label>

      <label>
        Tipo
        <select value={tipo} onChange={(e) => setTipo(e.target.value as TipoProducto)}>
          <option value="PIZZA">Pizza</option>
          <option value="EMPANADA">Empanada</option>
        </select>
        {errores.tipo && <span className={styles.error}>{errores.tipo}</span>}
      </label>

      {errores.general && <span className={styles.error}>{errores.general}</span>}

      <button type="submit" disabled={enviando}>
        {enviando ? "Guardando..." : "Agregar producto"}
      </button>

      {mensaje && <p role="status">{mensaje}</p>}
    </form>
  );
}
