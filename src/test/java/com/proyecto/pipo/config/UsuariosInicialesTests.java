package com.proyecto.pipo.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.proyecto.pipo.model.Rol;
import com.proyecto.pipo.model.Usuario;
import com.proyecto.pipo.repository.UsuarioRepository;

class UsuariosInicialesTests {

	private final UsuarioRepository repository = mock(UsuarioRepository.class);
	private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);

	private String email = "";

	private CommandLineRunner runner(String username, String password, String... perfiles) {
		MockEnvironment entorno = new MockEnvironment();
		entorno.setActiveProfiles(perfiles);
		return new UsuariosIniciales().crearAdminInicial(repository, encoder, entorno, username, password, email);
	}

	private Usuario usuarioGuardado() {
		ArgumentCaptor<Usuario> guardado = ArgumentCaptor.forClass(Usuario.class);
		verify(repository).save(guardado.capture());
		return guardado.getValue();
	}

	@Test
	void creaElAdminConLaContraseniaConfigurada() throws Exception {
		when(repository.count()).thenReturn(0L);

		runner("admin", "clave-larga-123", "prod").run();

		Usuario admin = usuarioGuardado();
		assertThat(admin.getUsername()).isEqualTo("admin");
		assertThat(admin.getRol()).isEqualTo(Rol.ADMIN);
		assertThat(admin.getId()).isNull();
		assertThat(encoder.matches("clave-larga-123", admin.getPasswordHash())).isTrue();
	}

	@Test
	void guardaUnHashYNuncaLaContraseniaEnClaro() throws Exception {
		when(repository.count()).thenReturn(0L);

		runner("admin", "clave-larga-123", "prod").run();

		Usuario admin = usuarioGuardado();
		assertThat(admin.getPasswordHash()).isNotEqualTo("clave-larga-123").startsWith("$2");
	}

	@Test
	void guardaElUsuarioEnMinusculasYSinEspacios() throws Exception {
		when(repository.count()).thenReturn(0L);

		runner("  Admin ", "clave-larga-123", "prod").run();

		assertThat(usuarioGuardado().getUsername()).isEqualTo("admin");
	}

	@Test
	void noCreaNadaSiYaHayUsuarios() throws Exception {
		when(repository.count()).thenReturn(1L);

		runner("admin", "clave-larga-123", "prod").run();

		verify(repository, never()).save(any());
	}

	@Test
	void enDevSinContraseniaConfiguradaGeneraUnaAlAzar() throws Exception {
		when(repository.count()).thenReturn(0L);

		runner("admin", "", "dev").run();

		Usuario admin = usuarioGuardado();
		assertThat(admin.getRol()).isEqualTo(Rol.ADMIN);
		assertThat(admin.getPasswordHash()).startsWith("$2");
	}

	@Test
	void fueraDeDevSinContraseniaNoCreaNingunUsuarioNiAdminSinClave() throws Exception {
		when(repository.count()).thenReturn(0L);

		assertThatCode(() -> runner("admin", "", "prod").run()).doesNotThrowAnyException();

		// Un admin con contraseña conocida o vacía en producción sería un agujero: mejor ninguno.
		verify(repository, never()).save(any());
	}

	@ParameterizedTest
	@ValueSource(strings = { "abc", "12345", "1234567" })
	void rechazaUnaContraseniaConMenosDeOchoCaracteres(String corta) {
		when(repository.count()).thenReturn(0L);

		assertThatThrownBy(() -> runner("admin", corta, "prod").run())
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("tiene " + corta.length() + " caracteres");
		verify(repository, never()).save(any());
	}

	@Test
	void rechazaUnaContraseniaConMasDeSetentaYDosCaracteres() {
		when(repository.count()).thenReturn(0L);

		assertThatThrownBy(() -> runner("admin", "a".repeat(73), "prod").run())
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("73 caracteres");
		verify(repository, never()).save(any());
	}

	@Test
	void elMensajeDeErrorNuncaMuestraLaContrasenia() {
		when(repository.count()).thenReturn(0L);

		assertThatThrownBy(() -> runner("admin", "secreta", "prod").run())
				.isInstanceOf(IllegalStateException.class)
				.hasMessageNotContaining("secreta");
	}

	@ParameterizedTest
	@ValueSource(ints = { 8, 72 })
	void aceptaLosLimitesDeLargoDeLaContrasenia(int largo) throws Exception {
		when(repository.count()).thenReturn(0L);

		runner("admin", "a".repeat(largo), "prod").run();

		assertThat(usuarioGuardado().getUsername()).isEqualTo("admin");
	}

	@Test
	void guardaElMailDelAdminEnMinusculas() throws Exception {
		when(repository.count()).thenReturn(0L);
		email = "  Admin@Ejemplo.COM ";

		runner("admin", "clave-larga-123", "prod").run();

		assertThat(usuarioGuardado().getEmail()).isEqualTo("admin@ejemplo.com");
	}

	@Test
	void sinMailConfiguradoElAdminQuedaSinMail() throws Exception {
		when(repository.count()).thenReturn(0L);

		runner("admin", "clave-larga-123", "prod").run();

		assertThat(usuarioGuardado().getEmail()).isNull();
	}

}
