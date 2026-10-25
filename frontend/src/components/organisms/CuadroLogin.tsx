"use client";

import Link from "next/link";
import { useState } from "react";
import Aviso from "@/components/atoms/Aviso";
import Boton from "@/components/atoms/Boton";
import CampoTexto from "@/components/molecules/CampoTexto";
import CuadroCuenta from "@/components/molecules/CuadroCuenta";
import { ErrorLogin, login, MENSAJE_SIN_CONEXION } from "@/services/api";
import styles from "@/styles/organisms/Cuenta.module.css";

// Cuadro centrado de la pantalla de login, con la franja de cuadros de mantel en el borde superior.
export default function CuadroLogin() {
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
        e instanceof ErrorLogin ? e.message : MENSAJE_SIN_CONEXION,
      );
      setPassword("");
      setEnviando(false);
    }
  }

  return (
    <CuadroCuenta id="titulo-login" titulo="Iniciar sesión">
      <p className={styles.texto}>Ingresá con tu usuario para entrar a Pipo.</p>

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

        {error && <Aviso variante="error">{error}</Aviso>}

        <Boton type="submit" bloque disabled={enviando}>
          {enviando ? "Entrando..." : "Entrar"}
        </Boton>
      </form>

      <p className={styles.olvido}>
        <Link href="/recuperar">¿Olvidaste tu usuario o tu contraseña?</Link>
      </p>

      <p className={styles.pregunta}>¿Todavía no tenés cuenta?</p>
      <Boton href="/registro" variante="secundario" bloque>
        Crear cuenta
      </Boton>
    </CuadroCuenta>
  );
}
