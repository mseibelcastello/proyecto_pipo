import CuadroRecuperar from "@/components/organisms/CuadroRecuperar";
import PlantillaLogin from "@/components/templates/PlantillaLogin";

export const metadata = {
  title: "Recuperar cuenta - Pipo",
};

export default function Recuperar() {
  return (
    <PlantillaLogin>
      <CuadroRecuperar />
    </PlantillaLogin>
  );
}
