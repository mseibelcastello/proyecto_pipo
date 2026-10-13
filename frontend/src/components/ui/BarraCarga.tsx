export default function BarraCarga({ descripcion }: { descripcion: string }) {
  return (
    <div className="progress" role="progressbar" aria-label={descripcion}>
      <div className="indeterminate" />
    </div>
  );
}
