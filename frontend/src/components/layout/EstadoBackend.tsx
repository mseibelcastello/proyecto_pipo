import Pildora from "@/components/ui/Pildora";
import { getPing, type Ping } from "@/services/api";

// Componente de servidor asíncrono: se ejecuta en Node, no en el navegador.
export default async function EstadoBackend() {
  let ping: Ping | null = null;

  try {
    ping = await getPing();
  } catch {
    // El backend está apagado o respondió con error.
  }

  if (!ping) {
    return (
      <Pildora variante="error" icono="error" titulo="¿Está corriendo el backend en el puerto 8080?">
        Sin conexión con el backend
      </Pildora>
    );
  }

  return (
    <Pildora variante="ok" icono="check_circle">
      {ping.status === "ok" ? "Backend conectado" : `Backend: ${ping.status}`}
    </Pildora>
  );
}
