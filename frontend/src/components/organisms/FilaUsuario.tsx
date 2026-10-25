"use client";

import { useRouter } from "next/navigation";
import { useState } from "react";
import Aviso from "@/components/atoms/Aviso";
import Boton from "@/components/atoms/Boton";
import Chip from "@/components/atoms/Chip";
import Selector from "@/components/atoms/Selector";
import { OPCIONES_ROL, ROLES } from "@/lib/tipos";
import { aceptarUsuario, cambiarRolUsuario, eliminarUsuario, ErrorValidacion } from "@/services/api";
import styles from "@/styles/organisms/FilaUsuario.module.css";
import type { Rol, UsuarioAdmin } from "@/types/usuario";

type Props = {
  usuario: UsuarioAdmin;
  esYo: boolean; // el administrador que está mirando la pantalla: no puede cambiarse el rol ni eliminarse
  vence?: { texto: string; vencido: boolean }; // solo si no confirmó el mail: cuándo vence su link
};

// Un usuario con lo que se le puede hacer. Si está pendiente: elegir el rol y aceptarlo o rechazarlo.
// Si todavía no confirmó el mail: solo se ve cuándo vence su link, y se lo puede descartar.
// Si ya está activo: cambiarle el rol o eliminarlo.
export default function FilaUsuario({ usuario, esYo, vence }: Props) {
  const router = useRouter();
  const pendiente = usuario.estado === "PENDIENTE";
  const sinConfirmar = usuario.estado === "SIN_VERIFICAR";
  const [rol, setRol] = useState<Rol>(usuario.rol);
  const [confirmando, setConfirmando] = useState(false);
  const [ocupado, setOcupado] = useState(false);
  const [error, setError] = useState("");

  // Ejecuta una acción y, si sale bien, vuelve a pedir la lista al servidor para que se vea el cambio.
  async function ejecutar(accion: () => Promise<unknown>) {
    setOcupado(true);
    setError("");
    try {
      await accion();
      setConfirmando(false);
      router.refresh();
    } catch (e) {
      setRol(usuario.rol);
      setError(
        e instanceof ErrorValidacion
          ? (Object.values(e.errores)[0] ?? "No se pudo hacer el cambio")
          : "No se pudo completar la operación. ¿Está corriendo el backend?",
      );
    } finally {
      setOcupado(false);
    }
  }

  function cambiarRol(nuevo: Rol) {
    setRol(nuevo);
    if (!pendiente) {
      void ejecutar(() => cambiarRolUsuario(usuario.id, nuevo));
    }
  }

  return (
    <li className={styles.fila}>
      <div className={styles.datos}>
        <span className={styles.nombre}>{usuario.username}</span>
        {esYo && <Chip variante="corteza">Vos</Chip>}
        {usuario.email && <span className={styles.rol}>{usuario.email}</span>}
        {vence && <Chip variante={vence.vencido ? "tomate" : "neutro"}>{vence.texto}</Chip>}
        {esYo && <span className={styles.rol}>{ROLES[usuario.rol].etiqueta}</span>}
      </div>

      {!esYo && (
        <div className={styles.acciones}>
          {!sinConfirmar && (
            <Selector
              valor={rol}
              opciones={OPCIONES_ROL}
              onCambio={cambiarRol}
              disabled={ocupado}
              aria-label={`Rol de ${usuario.username}`}
            />
          )}

          {pendiente && (
            <Boton chico disabled={ocupado} onClick={() => ejecutar(() => aceptarUsuario(usuario.id, rol))}>
              Aceptar
            </Boton>
          )}

          {!confirmando ? (
            <Boton
              variante={pendiente || sinConfirmar ? "secundario" : "peligro"}
              chico
              disabled={ocupado}
              onClick={() => setConfirmando(true)}
            >
              {sinConfirmar ? "Descartar" : pendiente ? "Rechazar" : "Eliminar"}
            </Boton>
          ) : (
            <span className={styles.confirmacion}>
              <span>{sinConfirmar ? "¿Descartar?" : pendiente ? "¿Rechazar?" : "¿Eliminar?"}</span>
              <Boton variante="peligro" chico disabled={ocupado} onClick={() => ejecutar(() => eliminarUsuario(usuario.id))}>
                Sí
              </Boton>
              <Boton variante="secundario" chico disabled={ocupado} onClick={() => setConfirmando(false)}>
                No
              </Boton>
            </span>
          )}
        </div>
      )}

      {error && (
        <div className={styles.error}>
          <Aviso variante="error">{error}</Aviso>
        </div>
      )}
    </li>
  );
}
