import { getYo } from "@/services/servidor";
import BotonSesion from "./BotonSesion";
import Cabecera from "./Cabecera";
import MenuNavegacion from "./MenuNavegacion";

// La cabecera de las pantallas con sesión: el menú y el botón dependen de quién está logueado.
export default async function CabeceraConSesion() {
  const usuario = await getYo();

  return (
    <Cabecera menu={<MenuNavegacion rol={usuario.rol} />}>
      <BotonSesion usuario={usuario} />
    </Cabecera>
  );
}
