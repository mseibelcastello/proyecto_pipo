"use client";

import { useState } from "react";
import Aviso from "@/components/atoms/Aviso";
import Boton from "@/components/atoms/Boton";
import CampoTexto from "@/components/molecules/CampoTexto";
import CuadroCuenta from "@/components/molecules/CuadroCuenta";
import { erroresDe, olvideElUsuario, olvideLaClave } from "@/services/api";
import styles from "@/styles/organisms/Cuenta.module.css";

// Recuperar la cuenta con el mail: un link para elegir otra contraseña, o un mail que recuerda el usuario.
// La respuesta es siempre la misma, haya o no una cuenta con ese mail, para no revelar quién está registrado.
export default function CuadroRecuperar() {
  const [email, setEmail] = useState("");
  const [errores, setErrores] = useState<Record<string, string>>({});
  const [enviando, setEnviando] = useState(false);
  const [enviado, setEnviado] = useState(false);

  async function pedir(accion: (mail: string) => Promise<void>) {
    setErrores({});
    setEnviando(true);
    try {
      await accion(email);
      setEnviado(true);
    } catch (e) {
      setErrores(erroresDe(e));
    } finally {
      setEnviando(false);
    }
  }

  return (
    <CuadroCuenta id="titulo-recuperar" titulo="Recuperar mi cuenta">
      {enviado ? (
        <>
          <div className={styles.separado}>
            <Aviso variante="ok">
              Si hay una cuenta con ese mail, te mandamos un mail. Puede tardar un minuto; revisá también el spam.
            </Aviso>
          </div>
          <Boton href="/login" bloque>
            Volver a iniciar sesión
          </Boton>
        </>
      ) : (
        <>
          <p className={styles.texto}>Poné el mail con el que te registraste.</p>

          <form
            onSubmit={(evento) => {
              // Enter en el campo dispara la acción principal (el link para cambiar la contraseña).
              evento.preventDefault();
              if (!enviando) {
                void pedir(olvideLaClave);
              }
            }}
            noValidate
          >
            <CampoTexto
              id="recuperar-email"
              etiqueta="Mail"
              tipo="email"
              valor={email}
              onCambio={setEmail}
              autoComplete="email"
              maxLength={254}
              error={errores.email}
            />

            {errores.general && <Aviso variante="error">{errores.general}</Aviso>}

            <Boton type="submit" bloque disabled={enviando}>
              Cambiar mi contraseña
            </Boton>
            <div className={styles.alternativa}>
              <Boton variante="secundario" bloque disabled={enviando} onClick={() => pedir(olvideElUsuario)}>
                Recordarme mi usuario
              </Boton>
            </div>
          </form>

          <div className={styles.alternativa}>
            <Boton href="/login" variante="secundario" bloque>
              Volver
            </Boton>
          </div>
        </>
      )}
    </CuadroCuenta>
  );
}
