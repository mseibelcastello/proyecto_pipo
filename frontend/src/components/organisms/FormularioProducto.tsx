"use client";

import { useState } from "react";
import Aviso from "@/components/atoms/Aviso";
import Boton from "@/components/atoms/Boton";
import CampoSelect from "@/components/molecules/CampoSelect";
import CampoTexto from "@/components/molecules/CampoTexto";
import { OPCIONES_TIPO } from "@/lib/tipos";
import { actualizarProducto, crearProducto, ErrorValidacion } from "@/services/api";
import styles from "@/styles/organisms/FormularioProducto.module.css";
import type { Producto, TipoProducto } from "@/types/producto";

type Props = {
  // Si se pasa un producto, el formulario edita ese producto; si no, crea uno nuevo.
  producto?: Producto;
  onGuardado: (producto: Producto) => void;
  onCancelar?: () => void; // si se pasa, agrega un botón "Cancelar"
  apilado?: boolean; // los botones ocupan todo el ancho, uno debajo del otro (para paneles angostos)
};

type Mensaje = { variante: "ok" | "error"; texto: string };

export default function FormularioProducto({ producto, onGuardado, onCancelar, apilado = false }: Props) {
  const editando = producto !== undefined;
  const [nombre, setNombre] = useState(producto?.nombre ?? "");
  const [precio, setPrecio] = useState(producto ? String(producto.precio) : "");
  const [tipo, setTipo] = useState<TipoProducto>(producto?.tipo ?? "PIZZA");
  const [errores, setErrores] = useState<Record<string, string>>({});
  const [mensaje, setMensaje] = useState<Mensaje | null>(null);
  const [enviando, setEnviando] = useState(false);

  async function enviar(evento: React.FormEvent<HTMLFormElement>) {
    evento.preventDefault(); // evita que el navegador recargue la página
    setErrores({});
    setMensaje(null);
    setEnviando(true);

    const datos = {
      nombre,
      precio: precio === "" ? null : Number(precio),
      tipo,
    };

    try {
      const guardado = editando
        ? await actualizarProducto(producto.id, datos)
        : await crearProducto(datos);
      onGuardado(guardado);
      if (!editando) {
        setMensaje({ variante: "ok", texto: `Producto "${guardado.nombre}" creado` });
        setNombre("");
        setPrecio("");
      }
    } catch (error) {
      if (error instanceof ErrorValidacion) {
        setErrores(error.errores);
      } else {
        setMensaje({
          variante: "error",
          texto: "No se pudo guardar el producto. ¿Está corriendo el backend?",
        });
      }
    } finally {
      setEnviando(false);
    }
  }

  const idBase = editando ? `producto-${producto.id}` : "producto-nuevo";

  return (
    <form onSubmit={enviar} noValidate>
      <CampoTexto
        id={`${idBase}-nombre`}
        etiqueta="Nombre"
        valor={nombre}
        onCambio={setNombre}
        error={errores.nombre}
      />
      <CampoTexto
        id={`${idBase}-precio`}
        etiqueta="Precio en pesos"
        tipo="number"
        paso="0.01"
        valor={precio}
        onCambio={setPrecio}
        error={errores.precio}
      />
      <CampoSelect
        id={`${idBase}-tipo`}
        etiqueta="Tipo"
        valor={tipo}
        opciones={OPCIONES_TIPO}
        onCambio={setTipo}
        error={errores.tipo}
      />

      {errores.general && <Aviso variante="error">{errores.general}</Aviso>}

      <div className={`${styles.acciones}${apilado ? ` ${styles.apilado}` : ""}`}>
        <Boton type="submit" grande bloque={apilado} disabled={enviando}>
          {enviando ? "Guardando..." : editando ? "Guardar cambios" : "Agregar producto"}
        </Boton>
        {editando && onCancelar && (
          <Boton variante="secundario" grande bloque={apilado} onClick={onCancelar} disabled={enviando}>
            Cancelar
          </Boton>
        )}
      </div>

      {mensaje && (
        <div className={styles.mensaje}>
          <Aviso variante={mensaje.variante} rol="status">
            {mensaje.texto}
          </Aviso>
        </div>
      )}
    </form>
  );
}
