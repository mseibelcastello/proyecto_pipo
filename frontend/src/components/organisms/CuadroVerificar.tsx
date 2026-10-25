"use client";

import { useState } from "react";
import Aviso from "@/components/atoms/Aviso";
import Boton from "@/components/atoms/Boton";
import FranjaCuadros from "@/components/atoms/FranjaCuadros";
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

  return (
    <section className={styles.cuadro} aria-labelledby="titulo-verificar">
      <FranjaCuadros />
      <div className={styles.contenido}>
        <h2 id="titulo-verificar" className={styles.titulo}>
          Confirmar mail
        </h2>

        {estado === "listo" ? (
          <>
            <div className={styles.separado}>
              <Aviso variante="ok">
                Listo, tu mail está confirmado. Tu solicitud ya le llegó a un administrador: cuando la acepte vas a
                poder entrar.
              </Aviso>
            </div>
            <Boton href="/login" bloque>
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
            <div className={styles.alternativa}>
              <Boton href="/registro" variante="secundario" bloque>
                Pedir un link nuevo
              </Boton>
            </div>
          </>
        )}
      </div>
    </section>
  );
}
