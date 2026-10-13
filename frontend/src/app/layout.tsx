import type { Metadata } from "next";
import Pie from "@/components/layout/Pie";
import "@/styles/globals.css";

export const metadata: Metadata = {
  title: "Pipo",
  description: "Fábrica de pizzas y empanadas",
};

export default function RootLayout({ children }: LayoutProps<"/">) {
  return (
    <html lang="es">
      <body>
        {children}
        <Pie />
      </body>
    </html>
  );
}
