"use client";

import { useState } from "react";
import Aviso from "@/components/ui/Aviso";
import Boton from "@/components/ui/Boton";
import CampoTexto from "@/components/ui/CampoTexto";
import { ErrorLogin, login } from "@/services/api";

export default function FormularioLogin() {
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [enviando, setEnviando] = useState(false);

  async function enviar(evento: React.FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    setError("");
    setEnviando(true);

    try {
      await login(username, password);
      // Carga completa (no navegación interna): la página nueva ya parte con la cookie de sesión.
      // eslint-disable-next-line @next/next/no-location-assign-relative-destination
      window.location.assign("/");
    } catch (e) {
      setError(
        e instanceof ErrorLogin ? e.message : "No se pudo conectar con el servidor. ¿Está corriendo el backend?",
      );
      setPassword("");
      setEnviando(false);
    }
  }

  return (
    <form onSubmit={enviar}>
      <CampoTexto
        id="login-usuario"
        etiqueta="Usuario"
        valor={username}
        onCambio={setUsername}
        autoComplete="username"
        maxLength={50}
        requerido
      />
      <CampoTexto
        id="login-password"
        etiqueta="Contraseña"
        tipo="password"
        valor={password}
        onCambio={setPassword}
        autoComplete="current-password"
        maxLength={72}
        requerido
      />

      <div className="acciones-formulario">
        <Boton type="submit" icono="login" disabled={enviando}>
          {enviando ? "Entrando..." : "Entrar"}
        </Boton>
      </div>

      {error && <Aviso variante="error">{error}</Aviso>}
    </form>
  );
}
