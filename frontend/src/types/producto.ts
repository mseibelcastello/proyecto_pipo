export type TipoProducto = "PIZZA" | "EMPANADA";

export type Producto = {
  id: number;
  nombre: string;
  precio: number;
  tipo: TipoProducto;
};
