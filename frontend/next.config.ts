import type { NextConfig } from "next";

// Dirección del backend Spring, vista desde el servidor de Next (no desde el navegador).
const API_URL = process.env.API_URL ?? "http://localhost:8080";

const nextConfig: NextConfig = {
  // El navegador pide /api/... al propio Next, y Next lo reenvía al backend.
  // Así el front funciona desde cualquier equipo sin tocar CORS ni URLs.
  async rewrites() {
    return [{ source: "/api/:path*", destination: `${API_URL}/api/:path*` }];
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
