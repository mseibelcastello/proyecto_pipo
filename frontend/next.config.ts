import type { NextConfig } from "next";

// Dirección del backend Spring, vista desde el servidor de Next (no desde el navegador).
const API_URL = process.env.API_URL ?? "http://localhost:8080";

const nextConfig: NextConfig = {
  // El navegador pide /api/... al propio Next, y Next lo reenvía al backend.
  // Así el front funciona desde cualquier equipo sin tocar CORS ni URLs.
  async rewrites() {
    return [{ source: "/api/:path*", destination: `${API_URL}/api/:path*` }];
  },
  // Equipos de la red que pueden abrir el servidor de desarrollo (npm run dev).
  allowedDevOrigins: ["192.168.1.99"],
  cacheComponents: true,
  partialPrefetching: true,
};

export default nextConfig;
