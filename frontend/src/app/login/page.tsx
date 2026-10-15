import CuadroLogin from "@/components/organisms/CuadroLogin";
import PlantillaLogin from "@/components/templates/PlantillaLogin";

export const metadata = {
  title: "Iniciar sesión - Pipo",
};

export default function Login() {
  return (
    <PlantillaLogin>
      <CuadroLogin />
    </PlantillaLogin>
  );
}
