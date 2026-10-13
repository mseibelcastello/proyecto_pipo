import type { ReactNode } from "react";

type Props = {
  titulo: ReactNode;
  subtitulo?: string;
  acciones?: ReactNode; // botones a la derecha del título
  destacada?: boolean; // borde dorado, para indicar que se está editando
  children: ReactNode;
};

export default function Tarjeta({ titulo, subtitulo, acciones, destacada = false, children }: Props) {
  const encabezado = <h2 className="card-title">{titulo}</h2>;

  return (
    <section className={`card${destacada ? " card--edicion" : ""}`}>
      <div className="card-content">
        {acciones ? (
          <div className="encabezado-lista">
            {encabezado}
            {acciones}
          </div>
        ) : (
          encabezado
        )}
        {subtitulo && <p className="subtitulo">{subtitulo}</p>}
        {children}
      </div>
    </section>
  );
}
