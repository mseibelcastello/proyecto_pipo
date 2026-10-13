import FranjaCuadros from "@/components/ui/FranjaCuadros";
import styles from "@/styles/auth/CuadroLogin.module.css";
import FormularioLogin from "./FormularioLogin";

// Cuadro centrado de la pantalla de login, con la franja de cuadros de mantel en el borde superior.
export default function CuadroLogin() {
  return (
    <section className={styles.cuadro} aria-labelledby="titulo-login">
      <FranjaCuadros />
      <div className={styles.contenido}>
        <h2 id="titulo-login" className={styles.titulo}>
          Iniciar sesión
        </h2>
        <p className={styles.texto}>Ingresá con tu usuario para entrar a Pipo.</p>
        <FormularioLogin />
      </div>
    </section>
  );
}
