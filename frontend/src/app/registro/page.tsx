import CuadroRegistro from "@/components/organisms/CuadroRegistro";
import PlantillaLogin from "@/components/templates/PlantillaLogin";

export const metadata = {
  title: "Crear cuenta - Pipo",
};

export default function Registro() {
  return (
    <PlantillaLogin>
      <CuadroRegistro />
    </PlantillaLogin>
  );
}
