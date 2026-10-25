import type { NextConfig } from "next";

// Dirección del backend Spring, vista desde el servidor de Next (no desde el navegador).
const API_URL = process.env.API_URL ?? "http://localhost:8080";

const nextConfig: NextConfig = {
  // Orígenes (aparte de localhost) desde los que se abre el front en desarrollo: la LAN y los que
  // se definan en PIPO_DEV_ORIGINS (hostnames separados por coma, por ejemplo el de Tailscale Funnel).
  allowedDevOrigins: ["192.168.1.99", ...(process.env.PIPO_DEV_ORIGINS?.split(",") ?? [])],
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
  // Sin el aviso "Insight" de la esquina: en desarrollo, Next valida cada pantalla y avisa si una
  // navegación no sería instantánea. Con 'manual-warning' solo valida lo que lo pida con `instant`.
  experimental: {
    instantInsights: { validationLevel: "manual-warning" },
  },
  cacheComponents: true,
  partialPrefetching: true,
};

export default nextConfig;
