import type { Rol } from "@/types/usuario";

// Qué ve cada rol en el front. El backend lo hace cumplir de verdad: todo /api/usuarios responde 403
// a quien no es ADMIN. Productos y stock son para cualquier usuario con sesión.
export function puedeGestionarUsuarios(rol: Rol): boolean {
  return rol === "ADMIN";
}
