// La Content-Security-Policy (CSP) de Pipo: le dice al navegador de dónde puede cargar scripts, estilos y demás, y
// qué puede hacer la página. Aunque alguien lograra meter código en una pantalla, el navegador no lo ejecutaría.
//
// Los scripts y estilos solo corren si traen el "nonce" de ese pedido: un código al azar que se genera en cada
// carga (ver proxy.ts) y que Next le pone solo a lo suyo. Eso obliga a que todas las páginas se armen en cada
// pedido (por eso no usamos cacheComponents ni prerenderizado parcial: no pueden llevar nonce).

// "desarrollo" abre dos cosas que solo Next en modo desarrollo necesita: eval (para mostrar errores con detalle) y
// estilos en línea (para recargar los cambios al instante). En producción no hacen falta y quedan cerradas.
export function construirCsp(nonce: string, desarrollo: boolean): string {
  return [
    // Todo lo que no se nombra más abajo, solo del propio sitio.
    "default-src 'self'",
    // Scripts: los del sitio y los que llevan el nonce; 'strict-dynamic' deja que esos carguen a otros.
    // Sin 'unsafe-inline': un <script> inyectado, sin nonce, no corre.
    `script-src 'self' 'nonce-${nonce}' 'strict-dynamic'${desarrollo ? " 'unsafe-eval'" : ""}`,
    `style-src 'self' ${desarrollo ? "'unsafe-inline'" : `'nonce-${nonce}'`}`,
    "img-src 'self' data:",
    "font-src 'self'",
    // fetch y WebSocket: solo al propio sitio (la API pasa por Next, ver rewrites). Un script inyectado no podría
    // mandar datos a otro servidor.
    "connect-src 'self'",
    // Sin plugins, ni <base> que cambie los links, y los formularios solo se envían al propio sitio.
    "object-src 'none'",
    "base-uri 'self'",
    "form-action 'self'",
    // Nadie puede meter Pipo en un iframe (clickjacking).
    "frame-ancestors 'none'",
  ].join("; ");
}

// Un código al azar, distinto en cada pedido, que no se puede adivinar.
export function generarNonce(): string {
  return Buffer.from(crypto.randomUUID()).toString("base64");
}
