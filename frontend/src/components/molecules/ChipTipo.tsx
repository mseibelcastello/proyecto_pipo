import Chip from "@/components/atoms/Chip";
import { TIPOS } from "@/lib/tipos";
import type { TipoProducto } from "@/types/producto";

const VARIANTE = { PIZZA: "tomate", EMPANADA: "corteza" } as const;

// El tipo de un producto (pizza o empanada) como etiqueta de color.
export default function ChipTipo({ tipo }: { tipo: TipoProducto }) {
  return <Chip variante={VARIANTE[tipo]}>{TIPOS[tipo].etiqueta}</Chip>;
}
