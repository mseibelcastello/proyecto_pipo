import { redirect } from "next/navigation";
import { puedeGestionarProductos } from "@/lib/permisos";
import { getYo } from "@/services/servidor";

// No muestra nada: manda al inicio a quien no puede gestionar productos. Va al lado del contenido
// (no alrededor) para que la cabecera no parpadee mientras se consulta el usuario.
export default async function GuardiaProductos() {
  const usuario = await getYo();

  if (!puedeGestionarProductos(usuario.rol)) {
    redirect("/");
  }
  return null;
}
