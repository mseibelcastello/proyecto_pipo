"use client";

import { useState } from "react";
import { ErrorLogin, login } from "@/services/api";
import styles from "./FormularioProducto.module.css";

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
    <form onSubmit={enviar} className={styles.formulario}>
      <label>
        Usuario
        <input
          value={username}
          onChange={(e) => setUsername(e.target.value)}
          autoComplete="username"
          maxLength={50}
          required
        />
      </label>

      <label>
        Contraseña
        <input
          type="password"
          value={password}
          onChange={(e) => setPassword(e.target.value)}
          autoComplete="current-password"
          maxLength={72}
          required
        />
      </label>

      <button type="submit" disabled={enviando}>
        {enviando ? "Entrando..." : "Entrar"}
      </button>

      {error && (
        <p role="alert" className={styles.error}>
          {error}
        </p>
      )}
    </form>
  );
}
