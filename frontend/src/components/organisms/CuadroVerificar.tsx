"use client";

import { useState } from "react";
import Aviso from "@/components/atoms/Aviso";
import Boton from "@/components/atoms/Boton";
import FranjaCuadros from "@/components/atoms/FranjaCuadros";
import PasosCuenta from "@/components/molecules/PasosCuenta";
import { ErrorValidacion, verificarMail } from "@/services/api";
import styles from "@/styles/organisms/CuadroLogin.module.css";

// El link del mail de confirmación. Confirma con un botón y no al abrir la página: algunos programas de mail
// abren los links solos para revisarlos, y eso gastaría el link antes de que la persona lo toque.
export default function CuadroVerificar({ token }: { token: string }) {
  const [estado, setEstado] = useState<"esperando" | "enviando" | "listo">("esperando");
  const [error, setError] = useState("");

  async function confirmar() {
    setEstado("enviando");
    setError("");
    try {
      await verificarMail(token);
      setEstado("listo");
    } catch (e) {
      setError(
        e instanceof ErrorValidacion
          ? (Object.values(e.errores)[0] ?? "No se pudo confirmar el mail")
          : "No se pudo conectar con el servidor. ¿Está corriendo el backend?",
      );
      setEstado("esperando");
    }
  }

  const listo = estado === "listo";
  // Sin código el link está cortado (por ejemplo, copiado a medias del mail).
  const incompleto = token === "";

  return (
    <section className={styles.cuadro} aria-labelledby="titulo-verificar">
      <FranjaCuadros />
      <div className={styles.contenido}>
        <h2 id="titulo-verificar" className={styles.titulo}>
          {listo ? "¡Mail confirmado!" : "Confirmá tu mail"}
        </h2>

        {incompleto ? (
          <>
            <div className={styles.separado}>
              <Aviso variante="error">
                Este link está incompleto. Abrilo desde el mail que te mandamos, tal como llegó.
              </Aviso>
            </div>
            <Boton href="/registro" bloque>
              Pedir una cuenta de nuevo
            </Boton>
          </>
        ) : (
          <>
            <PasosCuenta actual={listo ? 3 : 2} />

            {listo ? (
              <>
                <p className={styles.texto}>
                  Tu solicitud ya está con un administrador. Cuando la acepte, vas a poder entrar con tu usuario y tu
                  contraseña. Por ahora no hay nada más para hacer.
                </p>
                <Boton href="/login" variante="secundario" bloque>
                  Ir a iniciar sesión
                </Boton>
              </>
            ) : (
              <>
                <p className={styles.texto}>Tocá el botón para confirmar que este mail es tuyo.</p>

                {error && (
                  <div className={styles.separado}>
                    <Aviso variante="error">{error}</Aviso>
                  </div>
                )}

                <Boton bloque onClick={confirmar} disabled={estado === "enviando"}>
                  {estado === "enviando" ? "Confirmando..." : "Confirmar mi mail"}
                </Boton>

                {error && (
                  <>
                    <p className={styles.pregunta}>
                      ¿Ya lo habías confirmado? Entrá con tu usuario. ¿El link venció? Pedí la cuenta de nuevo con el
                      mismo usuario y te mandamos otro mail.
                    </p>
                    <Boton href="/registro" variante="secundario" bloque>
                      Volver a registrarme
                    </Boton>
                  </>
                )}
              </>
            )}
          </>
        )}
      </div>
    </section>
  );
}
