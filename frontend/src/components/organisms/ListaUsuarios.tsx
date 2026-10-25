import TextoVacio from "@/components/atoms/TextoVacio";
import Tarjeta from "@/components/molecules/Tarjeta";
import { ahoraEnMilisegundos, describirVencimiento } from "@/lib/formato";
import { getUsuarios, getYo } from "@/services/servidor";
import styles from "@/styles/organisms/ListaUsuarios.module.css";
import FilaUsuario from "./FilaUsuario";

// Administración de usuarios, en tres grupos: los que esperan la aceptación del administrador (lo que hay que
// atender), los mails enviados que todavía no se confirmaron (con cuándo vence su link) y los que ya pueden entrar.
export default async function ListaUsuarios() {
  const [usuarios, yo] = await Promise.all([getUsuarios(), getYo()]);
  const pendientes = usuarios.filter((u) => u.estado === "PENDIENTE");
  const sinConfirmar = usuarios.filter((u) => u.estado === "SIN_VERIFICAR");
  const activos = usuarios.filter((u) => u.estado === "ACTIVO");
  const ahora = ahoraEnMilisegundos();

  return (
    <div className={styles.tarjetas}>
      <Tarjeta
        titulo={`Esperan tu aceptación (${pendientes.length})`}
        subtitulo="Ya confirmaron su mail. Aceptalos y dales un rol, o rechazalos."
      >
        {pendientes.length === 0 ? (
          <TextoVacio>No hay solicitudes esperando.</TextoVacio>
        ) : (
          <ul className={styles.lista}>
            {pendientes.map((usuario) => (
              <FilaUsuario key={usuario.id} usuario={usuario} esYo={false} />
            ))}
          </ul>
        )}
      </Tarjeta>

      <Tarjeta
        titulo={`Mails enviados sin confirmar (${sinConfirmar.length})`}
        subtitulo="Se registraron pero todavía no tocaron el link del mail. El link vale 24 horas; si vence, pueden volver a registrarse con el mismo usuario."
      >
        {sinConfirmar.length === 0 ? (
          <TextoVacio>No hay mails esperando confirmación.</TextoVacio>
        ) : (
          <ul className={styles.lista}>
            {sinConfirmar.map((usuario) => (
              <FilaUsuario
                key={usuario.id}
                usuario={usuario}
                esYo={false}
                vence={usuario.venceEn === null ? undefined : describirVencimiento(usuario.venceEn, ahora)}
              />
            ))}
          </ul>
        )}
      </Tarjeta>

      <Tarjeta titulo={`Usuarios validados (${activos.length})`} subtitulo="Ya pueden entrar a Pipo.">
        <ul className={styles.lista}>
          {activos.map((usuario) => (
            <FilaUsuario key={usuario.id} usuario={usuario} esYo={usuario.username === yo.username} />
          ))}
        </ul>
      </Tarjeta>
    </div>
  );
}
