import { Suspense } from "react";
import Cabecera from "@/components/layout/Cabecera";
import EstadoBackend from "@/components/layout/EstadoBackend";
import Pildora from "@/components/ui/Pildora";
import SeccionProductos from "@/components/productos/SeccionProductos";

export default function Home() {
  return (
    <>
      <Cabecera>
        <Suspense fallback={<Pildora>Conectando con el backend...</Pildora>}>
          <EstadoBackend />
        </Suspense>
      </Cabecera>

      <main className="container principal">
        <SeccionProductos />
      </main>
    </>
  );
}
