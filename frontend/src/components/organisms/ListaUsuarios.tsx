import TextoVacio from "@/components/atoms/TextoVacio";
import Tarjeta from "@/components/molecules/Tarjeta";
import { getUsuarios, getYo } from "@/services/servidor";
import styles from "@/styles/organisms/ListaUsuarios.module.css";
import FilaUsuario from "./FilaUsuario";

// Administración de usuarios: arriba las solicitudes que esperan respuesta, abajo quienes ya pueden entrar.
export default async function ListaUsuarios() {
  const [usuarios, yo] = await Promise.all([getUsuarios(), getYo()]);
  const pendientes = usuarios.filter((u) => u.estado === "PENDIENTE");
  const activos = usuarios.filter((u) => u.estado === "ACTIVO");

  return (
    <div className={styles.tarjetas}>
      <Tarjeta
        titulo="Solicitudes pendientes"
        subtitulo="Quien se registra desde el login queda acá hasta que lo aceptes y le des un rol."
      >
        {pendientes.length === 0 ? (
          <TextoVacio>No hay solicitudes pendientes.</TextoVacio>
        ) : (
          <ul className={styles.lista}>
            {pendientes.map((usuario) => (
              <FilaUsuario key={usuario.id} usuario={usuario} esYo={false} />
            ))}
          </ul>
        )}
      </Tarjeta>

      <Tarjeta titulo="Usuarios">
        <ul className={styles.lista}>
          {activos.map((usuario) => (
            <FilaUsuario key={usuario.id} usuario={usuario} esYo={usuario.username === yo.username} />
          ))}
        </ul>
      </Tarjeta>
    </div>
  );
}
