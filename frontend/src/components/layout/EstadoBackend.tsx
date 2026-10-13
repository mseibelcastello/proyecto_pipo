import { cookies } from "next/headers";
import Pildora from "@/components/ui/Pildora";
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
    return (
      <Pildora variante="error" icono="lock">
        La sesión venció, volvé a iniciar sesión
      </Pildora>
    );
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
