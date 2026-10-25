import { Suspense, type ReactNode } from "react";
import GuardiaProductos from "@/components/organisms/GuardiaProductos";

// Las pantallas de productos son solo para quien puede gestionarlos (ver lib/permisos.ts).
export default function LayoutProductos({ children }: { children: ReactNode }) {
  return (
    <>
      <Suspense>
        <GuardiaProductos />
      </Suspense>
      {children}
    </>
  );
}
