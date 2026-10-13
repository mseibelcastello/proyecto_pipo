import Icono from "@/components/ui/Icono";
import { TIPOS } from "@/lib/tipos";
import type { TipoProducto } from "@/types/producto";

export default function ChipTipo({ tipo }: { tipo: TipoProducto }) {
  return (
    <span className={`tipo tipo--${tipo.toLowerCase()}`}>
      <Icono nombre={TIPOS[tipo].icono} />
      {TIPOS[tipo].etiqueta}
    </span>
  );
}
