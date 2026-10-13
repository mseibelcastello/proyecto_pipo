type Props = {
  nombre: string; // nombre del ícono de Material Icons
  izquierda?: boolean; // a la izquierda del texto de un botón
};

export default function Icono({ nombre, izquierda = false }: Props) {
  return (
    <i className={`material-icons${izquierda ? " left" : ""}`} aria-hidden="true">
      {nombre}
    </i>
  );
}
