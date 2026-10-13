"use client";

import { useEffect, useState } from "react";
import { getYo, logout } from "@/services/api";
import type { Usuario } from "@/types/usuario";

const NOMBRE_ROL = { ADMIN: "Administrador", DUENIO: "Dueño", COCINA: "Cocina" } as const;

// Muestra quién está logueado y permite cerrar la sesión.
export default function BarraUsuario() {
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

  if (!usuario) {
    return null;
  }

  return (
    <p>
      {usuario.username} ({NOMBRE_ROL[usuario.rol]}){" "}
      <button onClick={cerrarSesion}>Cerrar sesión</button>
    </p>
  );
}
