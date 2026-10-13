import { Suspense } from "react";
import BarraUsuario from "@/components/auth/BarraUsuario";
import Cabecera from "@/components/layout/Cabecera";
import EstadoBackend from "@/components/layout/EstadoBackend";
import Pildora from "@/components/ui/Pildora";
import SeccionProductos from "@/components/productos/SeccionProductos";

export default function Home() {
  return (
    <>
      <Cabecera>
        <div className="cabecera-lateral">
          <BarraUsuario />
          <Suspense fallback={<Pildora>Conectando con el backend...</Pildora>}>
            <EstadoBackend />
          </Suspense>
        </div>
      </Cabecera>

      <main className="container principal">
        <SeccionProductos />
      </main>
    </>
  );
}
