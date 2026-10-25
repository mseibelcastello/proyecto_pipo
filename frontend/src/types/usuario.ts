export type Rol = "ADMIN" | "USUARIO";

export type EstadoUsuario = "PENDIENTE" | "ACTIVO";

// Quién está logueado.
export type Usuario = {
  username: string;
  rol: Rol;
};

// Un usuario tal como lo ve un administrador.
export type UsuarioAdmin = {
  id: number;
  username: string;
  rol: Rol;
  estado: EstadoUsuario;
};
