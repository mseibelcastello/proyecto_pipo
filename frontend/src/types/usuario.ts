export type Rol = "ADMIN" | "USUARIO";

// SIN_VERIFICAR (no confirmó el mail) no le llega nunca a la pantalla del administrador.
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
};
