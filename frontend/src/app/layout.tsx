import type { Metadata, Viewport } from "next";
import { connection } from "next/server";
import "@/styles/globals.css";

export const metadata: Metadata = {
  title: "Pipo",
  description: "Fábrica de pizzas y empanadas",
};

// Pantalla completa del dispositivo y color de la barra del navegador en el celular.
export const viewport: Viewport = {
  width: "device-width",
  initialScale: 1,
  themeColor: "#c42b1a",
};

// Cada pedido arma su página de nuevo (await connection()): la CSP lleva un código distinto por pedido (ver
// lib/csp.ts), y una página prerenderizada no podría tenerlo.
export default async function RootLayout({ children }: LayoutProps<"/">) {
  await connection();
  return (
    <html lang="es">
      <body>{children}</body>
    </html>
  );
}
