"use client";

import { useState } from "react";
import { getProductos } from "@/services/api";
import type { Producto } from "@/types/producto";
import styles from "./ListaProductos.module.css";

const formatoPrecio = new Intl.NumberFormat("es-AR", {
  style: "currency",
  currency: "ARS",
  maximumFractionDigits: 0,
});

type Estado = "oculta" | "cargando" | "visible" | "error";

// Componente cliente: se ejecuta en el navegador y guarda estado con useState.
export default function ListaProductos() {
  const [estado, setEstado] = useState<Estado>("oculta");
  const [productos, setProductos] = useState<Producto[]>([]);

  async function alternarLista() {
    if (estado === "visible") {
      setEstado("oculta");
      return;
    }

    setEstado("cargando");
    try {
      setProductos(await getProductos());
      setEstado("visible");
    } catch {
      setEstado("error");
    }
  }

  return (
    <section>
      <button onClick={alternarLista} disabled={estado === "cargando"}>
        {estado === "visible" ? "Ocultar lista de productos" : "Ver lista de productos"}
      </button>

      {estado === "cargando" && <p>Cargando productos...</p>}
      {estado === "error" && <p>No se pudieron cargar los productos.</p>}
      {estado === "visible" && productos.length === 0 && (
        <p>Todavía no hay productos cargados.</p>
      )}
      {estado === "visible" && productos.length > 0 && (
        <table className={styles.tabla}>
          <thead>
            <tr>
              <th>Nombre</th>
              <th>Tipo</th>
              <th className={styles.precio}>Precio</th>
            </tr>
          </thead>
          <tbody>
            {productos.map((producto) => (
              <tr key={producto.id}>
                <td>{producto.nombre}</td>
                <td>{producto.tipo === "PIZZA" ? "Pizza" : "Empanada"}</td>
                <td className={styles.precio}>{formatoPrecio.format(producto.precio)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </section>
  );
}
