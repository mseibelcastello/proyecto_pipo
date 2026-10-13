// Barra de progreso nativa del navegador, sin valor: indica "cargando".
export default function BarraCarga({ descripcion }: { descripcion: string }) {
  return <progress aria-label={descripcion} />;
}
