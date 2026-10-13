import { NextResponse } from "next/server";
import type { NextRequest } from "next/server";

// Nombre de la cookie con el JWT (el backend la crea, ver pipo.jwt.cookie-name).
const COOKIE_SESION = "pipo_token";

// Chequeo optimista: solo mira si la cookie existe para mandar al login sin pasar por la página.
// No valida el token (eso lo hace el backend en cada llamada a /api): una cookie vencida o falsa
// deja ver la pantalla vacía, pero la API responde 401 y api.ts vuelve al login.
// No se redirige "desde /login hacia /": con una cookie vencida se armaría un bucle.
export function proxy(request: NextRequest) {
  if (request.nextUrl.pathname === "/login" || request.cookies.has(COOKIE_SESION)) {
    return NextResponse.next();
  }
  return NextResponse.redirect(new URL("/login", request.url));
}

// No corre sobre /api (lo reenvía next.config.ts al backend, que valida solo) ni sobre archivos estáticos.
export const config = {
  matcher: ["/((?!api|_next/static|_next/image|favicon.ico).*)"],
};
