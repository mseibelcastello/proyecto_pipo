import Opcion from "@/components/molecules/Opcion";
import { puedeGestionarUsuarios } from "@/lib/permisos";
import { getUsuarios, getYo } from "@/services/servidor";

// Acceso del panel a la administración de usuarios. Solo lo ve un administrador, y avisa si hay solicitudes.
export default async function AccesoUsuarios() {
  const yo = await getYo();
  if (!puedeGestionarUsuarios(yo.rol)) {
    return null;
  }

  const pendientes = (await getUsuarios()).filter((u) => u.estado === "PENDIENTE").length;
  const descripcion =
    pendientes === 0
      ? "Aceptar solicitudes y cambiar roles"
      : `${pendientes} ${pendientes === 1 ? "solicitud espera" : "solicitudes esperan"} tu respuesta`;

  return <Opcion href="/usuarios" titulo="Usuarios" descripcion={descripcion} />;
}
