import type { Metadata, Viewport } from "next";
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

export default function RootLayout({ children }: LayoutProps<"/">) {
  return (
    <html lang="es">
      <body>{children}</body>
    </html>
  );
}
