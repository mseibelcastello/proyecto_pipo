import type { TipoProducto } from "./producto";

// El stock de hoy de un producto. Si todavía no se cargó, las cantidades son 0.
export type StockItem = {
  productoId: number;
  nombre: string;
  tipo: TipoProducto;
  cantidadInicial: number; // lo cargado a la mañana
  cantidadDisponible: number; // lo que queda después de los pedidos
};

// Lo que se envía al guardar: una cantidad por producto.
export type CantidadStock = {
  productoId: number;
  cantidad: number;
};
