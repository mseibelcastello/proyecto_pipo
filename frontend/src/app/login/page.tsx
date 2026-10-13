import FormularioLogin from "@/components/auth/FormularioLogin";
import Cabecera from "@/components/layout/Cabecera";
import Tarjeta from "@/components/ui/Tarjeta";

export const metadata = {
  title: "Iniciar sesión - Pipo",
};

export default function Login() {
  return (
    <>
      <Cabecera />
      <main className="container principal">
        <div className="row">
          <div className="col s12 m8 offset-m2 l4 offset-l4">
            <Tarjeta titulo="Iniciar sesión">
              <FormularioLogin />
            </Tarjeta>
          </div>
        </div>
      </main>
    </>
  );
}
