import { Suspense, type ReactNode } from "react";
import GuardiaUsuarios from "@/components/organisms/GuardiaUsuarios";

// La administración de usuarios es solo para administradores (ver lib/permisos.ts).
export default function LayoutUsuarios({ children }: { children: ReactNode }) {
  return (
    <>
      <Suspense>
        <GuardiaUsuarios />
      </Suspense>
      {children}
    </>
  );
}
