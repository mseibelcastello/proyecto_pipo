import type { NombreIcono } from "@/lib/navegacion";

// Dibujos de los íconos del menú (trazo de 2px sobre una grilla de 24).
const DIBUJOS: Record<NombreIcono, string[]> = {
  inicio: ["M3 10.5 12 3l9 7.5V20a1 1 0 0 1-1 1h-5v-6H9v6H4a1 1 0 0 1-1-1z"],
  productos: ["M8 6h13M8 12h13M8 18h13", "M3 6h.01M3 12h.01M3 18h.01"],
  stock: ["M21 8l-9-5-9 5v8l9 5 9-5z", "M3.3 7.5 12 12.5l8.7-5", "M12 22V12.5"],
  usuarios: [
    "M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2",
    "M9 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8z",
    "M22 21v-2a4 4 0 0 0-3-3.87",
    "M16 3.13a4 4 0 0 1 0 7.75",
  ],
};

export default function Icono({ nombre, tamano = 22 }: { nombre: NombreIcono; tamano?: number }) {
  return (
    <svg
      viewBox="0 0 24 24"
      width={tamano}
      height={tamano}
      fill="none"
      stroke="currentColor"
      strokeWidth="2"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
    >
      {DIBUJOS[nombre].map((d) => (
        <path key={d} d={d} />
      ))}
    </svg>
  );
}
