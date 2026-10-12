"use client";

import { useState } from "react";
import { eliminarProducto, getProductos } from "@/services/api";
import type { Producto } from "@/types/producto";
import FormularioProducto from "./FormularioProducto";
import styles from "./SeccionProductos.module.css";

const formatoPrecio = new Intl.NumberFormat("es-AR", {
  style: "currency",
  currency: "ARS",
  maximumFractionDigits: 0,
});

type Estado = "oculta" | "cargando" | "visible" | "error";

// Componente cliente: se ejecuta en el navegador y guarda estado con useState.
export default function SeccionProductos() {
  const [estado, setEstado] = useState<Estado>("oculta");
  const [productos, setProductos] = useState<Producto[]>([]);
  const [editando, setEditando] = useState<Producto | null>(null);
  const [confirmandoId, setConfirmandoId] = useState<number | null>(null);
  const [errorBorrado, setErrorBorrado] = useState("");

  async function alternarLista() {
    if (estado === "visible") {
      setEstado("oculta");
      setEditando(null);
      setConfirmandoId(null);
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

  // Si la lista está visible, el producto nuevo se agrega sin volver a pedirla.
  // Si está oculta, se vuelve a pedir completa cuando se muestre.
  function agregarProducto(producto: Producto) {
    if (estado === "visible") {
      setProductos([...productos, producto]);
    }
  }

  function reemplazarProducto(producto: Producto) {
    setProductos(productos.map((p) => (p.id === producto.id ? producto : p)));
    setEditando(null);
  }

  async function borrar(id: number) {
    setErrorBorrado("");
    try {
      await eliminarProducto(id);
      setProductos(productos.filter((p) => p.id !== id));
      if (editando?.id === id) {
        setEditando(null);
      }
    } catch {
      setErrorBorrado("No se pudo eliminar el producto. Probá de nuevo.");
    } finally {
      setConfirmandoId(null);
    }
  }

  return (
    <section>
      {editando ? (
        <>
          <h3>Editar producto</h3>
          {/* key: al cambiar de producto el formulario se reinicia con sus datos */}
          <FormularioProducto
            key={editando.id}
            producto={editando}
            onGuardado={reemplazarProducto}
            onCancelar={() => setEditando(null)}
          />
        </>
      ) : (
        <>
          <h3>Agregar producto</h3>
          <FormularioProducto key="nuevo" onGuardado={agregarProducto} />
        </>
      )}

      <h3>Lista</h3>
      <button onClick={alternarLista} disabled={estado === "cargando"}>
        {estado === "visible" ? "Ocultar lista de productos" : "Ver lista de productos"}
      </button>

      {estado === "cargando" && <p>Cargando productos...</p>}
      {estado === "error" && <p>No se pudieron cargar los productos.</p>}
      {errorBorrado && <p role="alert">{errorBorrado}</p>}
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
              <th>Acciones</th>
            </tr>
          </thead>
          <tbody>
            {productos.map((producto) => (
              <tr key={producto.id}>
                <td>{producto.nombre}</td>
                <td>{producto.tipo === "PIZZA" ? "Pizza" : "Empanada"}</td>
                <td className={styles.precio}>{formatoPrecio.format(producto.precio)}</td>
                <td className={styles.acciones}>
                  {confirmandoId === producto.id ? (
                    <>
                      ¿Eliminar?{" "}
                      <button onClick={() => borrar(producto.id)}>Sí</button>{" "}
                      <button onClick={() => setConfirmandoId(null)}>No</button>
                    </>
                  ) : (
                    <>
                      <button onClick={() => setEditando(producto)}>Editar</button>{" "}
                      <button onClick={() => setConfirmandoId(producto.id)}>Eliminar</button>
                    </>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </section>
  );
}
