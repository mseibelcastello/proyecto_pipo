"use client";

import { useState } from "react";
import Aviso from "@/components/atoms/Aviso";
import Boton from "@/components/atoms/Boton";
import FranjaCuadros from "@/components/atoms/FranjaCuadros";
import CampoTexto from "@/components/molecules/CampoTexto";
import PasosCuenta from "@/components/molecules/PasosCuenta";
import { ErrorValidacion, registrar } from "@/services/api";
import styles from "@/styles/organisms/CuadroLogin.module.css";

// Cuadro para pedir una cuenta nueva. No inicia sesión: un administrador tiene que aceptarla primero.
export default function CuadroRegistro() {
  const [username, setUsername] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [repetida, setRepetida] = useState("");
  const [errores, setErrores] = useState<Record<string, string>>({});
  const [enviando, setEnviando] = useState(false);
  const [enviada, setEnviada] = useState(false);

  async function enviar(evento: React.FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    if (password !== repetida) {
      setErrores({ repetida: "Las contraseñas no coinciden" });
      return;
    }

    setErrores({});
    setEnviando(true);
    try {
      await registrar(username, email, password);
      setEnviada(true);
    } catch (e) {
      setErrores(
        e instanceof ErrorValidacion
          ? e.errores
          : { general: "No se pudo conectar con el servidor. ¿Está corriendo el backend?" },
      );
    } finally {
      setEnviando(false);
    }
  }

  return (
    <section className={styles.cuadro} aria-labelledby="titulo-registro">
      <FranjaCuadros />
      <div className={styles.contenido}>
        <h2 id="titulo-registro" className={styles.titulo}>
          {enviada ? "Revisá tu mail" : "Crear cuenta"}
        </h2>

        {enviada ? (
          <>
            <PasosCuenta actual={2} />
            <div className={styles.separado}>
              <Aviso variante="ok">
                Te mandamos un mail a <strong>{email}</strong>. Tocá el link para confirmarlo (revisá también el spam):
                recién entonces tu solicitud le llega a un administrador, que tiene que aceptarla antes de que puedas
                entrar.
              </Aviso>
            </div>
            <Boton href="/login" bloque>
              Ir a iniciar sesión
            </Boton>
          </>
        ) : (
          <>
            <p className={styles.texto}>
              Elegí un usuario y una contraseña, y poné tu mail: te vamos a mandar un link para confirmarlo.
            </p>

            <form onSubmit={enviar} noValidate>
              <CampoTexto
                id="registro-usuario"
                etiqueta="Usuario"
                valor={username}
                onCambio={setUsername}
                autoComplete="username"
                maxLength={50}
                error={errores.username}
              />
              <CampoTexto
                id="registro-email"
                etiqueta="Mail"
                tipo="email"
                valor={email}
                onCambio={setEmail}
                autoComplete="email"
                maxLength={254}
                error={errores.email}
              />
              <CampoTexto
                id="registro-password"
                etiqueta="Contraseña (mínimo 8 caracteres)"
                tipo="password"
                valor={password}
                onCambio={setPassword}
                autoComplete="new-password"
                maxLength={72}
                error={errores.password}
              />
              <CampoTexto
                id="registro-repetida"
                etiqueta="Repetí la contraseña"
                tipo="password"
                valor={repetida}
                onCambio={setRepetida}
                autoComplete="new-password"
                maxLength={72}
                error={errores.repetida}
              />

              {errores.general && <Aviso variante="error">{errores.general}</Aviso>}

              <Boton type="submit" bloque disabled={enviando}>
                {enviando ? "Enviando..." : "Pedir cuenta"}
              </Boton>
            </form>

            <div className={styles.alternativa}>
              <Boton href="/login" variante="secundario" bloque>
                Ya tengo cuenta
              </Boton>
            </div>
          </>
        )}
      </div>
    </section>
  );
}
