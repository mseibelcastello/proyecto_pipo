import type { ReactNode } from "react";
import Marca from "./Marca";

type Props = {
  children?: ReactNode; // lo que va a la derecha de la marca, por ejemplo el estado del backend
};

export default function Cabecera({ children }: Props) {
  return (
    <header className="cabecera">
      <div className="container cabecera-contenido">
        <Marca />
        {children}
      </div>
    </header>
  );
}
