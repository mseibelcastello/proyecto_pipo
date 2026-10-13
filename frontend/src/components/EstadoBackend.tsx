import { cookies } from "next/headers";
import { ErrorNoAutenticado, getPing, type Ping } from "@/services/api";

// Componente de servidor asíncrono: se ejecuta en Node, no en el navegador.
export default async function EstadoBackend() {
  let ping: Ping | null = null;
  let sesionInvalida = false;

  try {
    // El ping también exige sesión: el servidor de Next reenvía la cookie del navegador.
    ping = await getPing((await cookies()).toString());
  } catch (error) {
    // El backend está apagado, respondió con error o la cookie ya no sirve.
    sesionInvalida = error instanceof ErrorNoAutenticado;
  }

  if (sesionInvalida) {
    return <p>Backend: la sesión venció, volvé a iniciar sesión</p>;
  }

  if (!ping) {
    return <p>Backend: no se pudo conectar (¿está corriendo en el puerto 8080?)</p>;
  }

  return <p>Backend: {ping.status}</p>;
}
