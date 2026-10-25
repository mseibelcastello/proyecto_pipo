export type Rol = "ADMIN" | "USUARIO";

// SIN_VERIFICAR: se registró pero todavía no tocó el link del mail. PENDIENTE: confirmó el mail y espera que un
// administrador la acepte. ACTIVO: ya puede entrar.
export type EstadoUsuario = "SIN_VERIFICAR" | "PENDIENTE" | "ACTIVO";

// Quién está logueado.
export type Usuario = {
  username: string;
  rol: Rol;
};

// Un usuario tal como lo ve un administrador.
export type UsuarioAdmin = {
  id: number;
  username: string;
  email: string | null; // los usuarios anteriores a pedir el mail no lo tienen
  rol: Rol;
  estado: EstadoUsuario;
  venceEn: number | null; // solo si no confirmó el mail: cuándo vence su link (milisegundos desde 1970)
};
