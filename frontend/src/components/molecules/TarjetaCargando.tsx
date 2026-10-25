import BarraCarga from "@/components/atoms/BarraCarga";
import Tarjeta from "./Tarjeta";

// Lo que se ve mientras llegan los datos de una pantalla: su tarjeta con la barra de carga.
export default function TarjetaCargando({ titulo, descripcion }: { titulo: string; descripcion: string }) {
  return (
    <Tarjeta titulo={titulo}>
      <BarraCarga descripcion={descripcion} />
    </Tarjeta>
  );
}
