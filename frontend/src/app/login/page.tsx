import FormularioLogin from "@/components/FormularioLogin";
import styles from "../page.module.css";

export const metadata = {
  title: "Iniciar sesión - Pipo",
};

export default function Login() {
  return (
    <div className={styles.page}>
      <main className={styles.main}>
        <h1>Pipo</h1>
        <h2>Iniciar sesión</h2>
        <FormularioLogin />
      </main>
    </div>
  );
}
