export type TipoProducto = "PIZZA" | "EMPANADA";

export type Producto = {
  id: number;
  nombre: string;
  precio: number;
  tipo: TipoProducto;
};

// Datos que se envían al backend para crear un producto.
export type NuevoProducto = {
  nombre: string;
  precio: number | null;
  tipo: TipoProducto;
};
