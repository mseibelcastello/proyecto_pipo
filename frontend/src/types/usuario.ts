export type Rol = "ADMIN" | "DUENIO" | "COCINA";

export type Usuario = {
  username: string;
  rol: Rol;
};
