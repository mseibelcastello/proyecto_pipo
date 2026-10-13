import CuadroLogin from "@/components/auth/CuadroLogin";
import Cabecera from "@/components/layout/Cabecera";
import styles from "@/styles/auth/PaginaLogin.module.css";

export const metadata = {
  title: "Iniciar sesión - Pipo",
};

export default function Login() {
  return (
    <>
      <Cabecera />
      <main className={styles.principal}>
        <CuadroLogin />
      </main>
    </>
  );
}
