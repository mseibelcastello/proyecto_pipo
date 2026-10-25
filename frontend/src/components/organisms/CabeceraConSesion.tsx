import { opcionesDeNavegacion } from "@/lib/navegacion";
import { getYo } from "@/services/servidor";
import BotonSesion from "./BotonSesion";
import Cabecera from "./Cabecera";
import EnlacesNavegacion from "./EnlacesNavegacion";
import MenuNavegacion from "./MenuNavegacion";

// La cabecera de las pantallas con sesión: el menú y el botón dependen de quién está logueado.
export default async function CabeceraConSesion() {
  const usuario = await getYo();
  const opciones = opcionesDeNavegacion(usuario.rol);

  return (
    <Cabecera menu={<MenuNavegacion opciones={opciones} />} enlaces={<EnlacesNavegacion opciones={opciones} />}>
      <BotonSesion usuario={usuario} />
    </Cabecera>
  );
}
