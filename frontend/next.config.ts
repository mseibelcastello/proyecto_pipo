import type { NextConfig } from "next";

// Dirección del backend Spring, vista desde el servidor de Next (no desde el navegador).
const API_URL = process.env.API_URL ?? "http://localhost:8080";

// Cabeceras de seguridad para todas las rutas (valen igual en desarrollo y en producción).
// No incluye Content-Security-Policy: lleva un código distinto por pedido, así que la arma src/proxy.ts (ver lib/csp.ts).
const cabecerasDeSeguridad = [
  { key: "Strict-Transport-Security", value: "max-age=63072000; includeSubDomains" },
  { key: "X-Content-Type-Options", value: "nosniff" },
  { key: "X-Frame-Options", value: "DENY" },
  { key: "Referrer-Policy", value: "strict-origin-when-cross-origin" },
  { key: "Permissions-Policy", value: "camera=(), microphone=(), geolocation=()" },
];

const nextConfig: NextConfig = {
  // Sin la cabecera x-powered-by: Next.js.
  poweredByHeader: false,
  // Salida mínima para la imagen de Docker (ver frontend/Dockerfile).
  output: "standalone",
  // Orígenes (aparte de localhost) desde los que se abre el front en desarrollo: la LAN y los que
  // se definan en PIPO_DEV_ORIGINS (hostnames separados por coma, por ejemplo el de Tailscale Funnel).
  allowedDevOrigins: ["192.168.1.99", ...(process.env.PIPO_DEV_ORIGINS?.split(",") ?? [])],
  // Cabeceras de seguridad en todas las rutas.
  async headers() {
    return [{ source: "/:path*", headers: cabecerasDeSeguridad }];
  },
  // El navegador pide /api/... al propio Next, y Next lo reenvía al backend.
  // Así el front funciona desde cualquier equipo sin tocar CORS ni URLs.
  async rewrites() {
    return [{ source: "/api/:path*", destination: `${API_URL}/api/:path*` }];
  },
  // Antes cada acción de productos tenía su pantalla (/productos/lista, /nuevo, /editar, /eliminar). Ahora está todo
  // en /productos: los links viejos (favoritos, mails) llevan ahí.
  async redirects() {
    return [{ source: "/productos/:resto+", destination: "/productos", permanent: false }];
  },
  // Sin el botón de Next que aparece en la esquina durante el desarrollo.
  devIndicators: false,

  // Sin cacheComponents ni prerenderizado parcial: la CSP con nonce necesita que cada página se arme en cada pedido.
};

export default nextConfig;
