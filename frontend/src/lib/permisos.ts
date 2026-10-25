import type { Rol } from "@/types/usuario";

// Qué ve cada rol en el front. Por ahora el backend deja usar toda la API a cualquier usuario con sesión
// (ver model/Rol.java), así que esto ordena las pantallas pero no es una barrera de seguridad.
export function puedeGestionarProductos(rol: Rol): boolean {
  return rol === "ADMIN" || rol === "DUENIO";
}
