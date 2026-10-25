import { redirect } from "next/navigation";
import { puedeGestionarUsuarios } from "@/lib/permisos";
import { getYo } from "@/services/servidor";

// No muestra nada: manda al inicio a quien no es administrador. Va al lado del contenido (no alrededor)
// para que la cabecera no parpadee mientras se consulta el usuario. La barrera real está en el backend.
export default async function GuardiaUsuarios() {
  const usuario = await getYo();

  if (!puedeGestionarUsuarios(usuario.rol)) {
    redirect("/");
  }
  return null;
}
