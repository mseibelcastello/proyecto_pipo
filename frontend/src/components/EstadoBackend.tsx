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
    return <p>Backend: no se pudo conectar (¿está corriendo en el puerto 8080?)</p>;
  }

  return <p>Backend: {ping.status}</p>;
}
