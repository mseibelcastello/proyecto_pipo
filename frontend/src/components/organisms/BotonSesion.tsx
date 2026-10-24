"use client";

import { useEffect, useState } from "react";
import Boton from "@/components/atoms/Boton";
import { getYo, logout } from "@/services/api";
import styles from "@/styles/organisms/BotonSesion.module.css";
import type { Usuario } from "@/types/usuario";

// Lado derecho de la cabecera: quién está logueado y el botón para cerrar la sesión.
export default function BotonSesion() {
  const [usuario, setUsuario] = useState<Usuario | null>(null);

  useEffect(() => {
    // Si la sesión no es válida, getYo() vuelve al login desde api.ts.
    getYo()
      .then(setUsuario)
      .catch(() => undefined);
  }, []);

  async function cerrarSesion() {
    await logout().catch(() => undefined);
    // Recarga completa a propósito: no debe quedar nada de la sesión en la caché del router.
    // eslint-disable-next-line @next/next/no-location-assign-relative-destination
    window.location.assign("/login");
  }

  return (
    <div className={styles.sesion}>
      {usuario && <span className={styles.usuario}>{usuario.username}</span>}
      <Boton variante="secundario" chico onClick={cerrarSesion}>
        Cerrar sesión
      </Boton>
    </div>
  );
}
