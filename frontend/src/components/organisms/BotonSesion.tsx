"use client";

import Boton from "@/components/atoms/Boton";
import { logout } from "@/services/api";
import styles from "@/styles/organisms/BotonSesion.module.css";
import type { Usuario } from "@/types/usuario";

// Lado derecho de la cabecera: quién está logueado y el botón para cerrar la sesión.
export default function BotonSesion({ usuario }: { usuario: Usuario }) {
  async function cerrarSesion() {
    await logout().catch(() => undefined);
    // Recarga completa a propósito: no debe quedar nada de la sesión en la caché del router.
    // eslint-disable-next-line @next/next/no-location-assign-relative-destination
    window.location.assign("/login");
  }

  return (
    <div className={styles.sesion}>
      <span className={styles.usuario}>{usuario.username}</span>
      <Boton variante="secundario" chico onClick={cerrarSesion}>
        Cerrar sesión
      </Boton>
    </div>
  );
}
