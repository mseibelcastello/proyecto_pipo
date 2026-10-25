"use client";

import { useState } from "react";
import Aviso from "@/components/atoms/Aviso";
import Boton from "@/components/atoms/Boton";
import FranjaCuadros from "@/components/atoms/FranjaCuadros";
import CampoTexto from "@/components/molecules/CampoTexto";
import { ErrorValidacion, restablecerClave } from "@/services/api";
import styles from "@/styles/organisms/CuadroLogin.module.css";

// El link del mail de recuperación: elegir la contraseña nueva. El link vale una sola vez.
export default function CuadroRestablecer({ token }: { token: string }) {
  const [password, setPassword] = useState("");
  const [repetida, setRepetida] = useState("");
  const [errores, setErrores] = useState<Record<string, string>>({});
  const [enviando, setEnviando] = useState(false);
  const [listo, setListo] = useState(false);

  async function enviar(evento: React.FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    if (password !== repetida) {
      setErrores({ repetida: "Las contraseñas no coinciden" });
      return;
    }

    setErrores({});
    setEnviando(true);
    try {
      await restablecerClave(token, password);
      setListo(true);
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
    <section className={styles.cuadro} aria-labelledby="titulo-restablecer">
      <FranjaCuadros />
      <div className={styles.contenido}>
        <h2 id="titulo-restablecer" className={styles.titulo}>
          Nueva contraseña
        </h2>

        {listo ? (
          <>
            <div className={styles.separado}>
              <Aviso variante="ok">Listo, tu contraseña cambió. Ya podés entrar con la nueva.</Aviso>
            </div>
            <Boton href="/login" bloque>
              Ir a iniciar sesión
            </Boton>
          </>
        ) : (
          <>
            <p className={styles.texto}>Elegí una contraseña nueva (mínimo 8 caracteres).</p>

            <form onSubmit={enviar} noValidate>
              <CampoTexto
                id="restablecer-password"
                etiqueta="Contraseña nueva"
                tipo="password"
                valor={password}
                onCambio={setPassword}
                autoComplete="new-password"
                maxLength={72}
                error={errores.password}
              />
              <CampoTexto
                id="restablecer-repetida"
                etiqueta="Repetí la contraseña"
                tipo="password"
                valor={repetida}
                onCambio={setRepetida}
                autoComplete="new-password"
                maxLength={72}
                error={errores.repetida}
              />

              {errores.general && (
                <div className={styles.separado}>
                  <Aviso variante="error">{errores.general}</Aviso>
                </div>
              )}

              <Boton type="submit" bloque disabled={enviando}>
                {enviando ? "Guardando..." : "Cambiar contraseña"}
              </Boton>
            </form>

            {errores.general && (
              <div className={styles.alternativa}>
                <Boton href="/recuperar" variante="secundario" bloque>
                  Pedir un link nuevo
                </Boton>
              </div>
            )}
          </>
        )}
      </div>
    </section>
  );
}
