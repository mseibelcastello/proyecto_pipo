import { NextResponse } from "next/server";
import type { NextRequest } from "next/server";
import { construirCsp, generarNonce } from "@/lib/csp";

// Nombre de la cookie con el JWT (el backend la crea, ver pipo.jwt.cookie-name).
const COOKIE_SESION = "pipo_token";

// Pantallas a las que se entra sin haber iniciado sesión.
const RUTAS_SIN_SESION = ["/login", "/registro", "/verificar", "/recuperar", "/restablecer"];

// Hace dos cosas en cada pedido de una pantalla:
// 1) Sesión: chequeo optimista, solo mira si la cookie existe para mandar al login sin pasar por la página.
//    No valida el token (eso lo hace el backend en cada llamada a /api): una cookie vencida o falsa deja ver la
//    pantalla vacía, pero la API responde 401 y api.ts vuelve al login.
//    No se redirige "desde /login hacia /": con una cookie vencida se armaría un bucle.
// 2) CSP: genera el nonce de este pedido y pone la política (ver lib/csp.ts). Se le pasa a Next en la cabecera del
//    pedido, de donde saca el nonce para sus propios scripts y estilos, y también va en la respuesta al navegador.
export function proxy(request: NextRequest) {
  if (!RUTAS_SIN_SESION.includes(request.nextUrl.pathname) && !request.cookies.has(COOKIE_SESION)) {
    return NextResponse.redirect(new URL("/login", request.url));
  }

  const nonce = generarNonce();
  const csp = construirCsp(nonce, process.env.NODE_ENV === "development");

  const cabeceras = new Headers(request.headers);
  cabeceras.set("x-nonce", nonce);
  cabeceras.set("Content-Security-Policy", csp);

  const respuesta = NextResponse.next({ request: { headers: cabeceras } });
  respuesta.headers.set("Content-Security-Policy", csp);
  return respuesta;
}

// No corre sobre /api (lo reenvía next.config.ts al backend, que valida solo), ni sobre archivos estáticos, ni sobre
// las precargas de los links (no son páginas que se muestren, y no necesitan nonce).
export const config = {
  matcher: [
    {
      source: "/((?!api|_next/static|_next/image|favicon.ico|icon.svg).*)",
      missing: [
        { type: "header", key: "next-router-prefetch" },
        { type: "header", key: "purpose", value: "prefetch" },
      ],
    },
  ],
};
