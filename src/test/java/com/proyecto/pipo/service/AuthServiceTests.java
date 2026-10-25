package com.proyecto.pipo.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.proyecto.pipo.dto.LoginRequest;
import com.proyecto.pipo.dto.UsuarioResponse;
import com.proyecto.pipo.exception.CredencialesInvalidasException;
import com.proyecto.pipo.exception.CuentaPendienteException;
import com.proyecto.pipo.exception.DemasiadosIntentosException;
import com.proyecto.pipo.model.EstadoUsuario;
import com.proyecto.pipo.model.Rol;
import com.proyecto.pipo.model.Usuario;
import com.proyecto.pipo.repository.UsuarioRepository;
import com.proyecto.pipo.security.JwtService;

@ExtendWith(MockitoExtension.class)
class AuthServiceTests {

	private static final String CLAVE = "clave-segura-1";

	@Mock
	private UsuarioRepository repository;

	// Costo 4 (el mínimo) para que los tests no tarden; en la app se usa el costo por defecto.
	// Genera los hashes de los usuarios de prueba; el que usa el servicio es otro (un espía), para
	// no llamarlo mientras Mockito está armando un when(...).
	private final PasswordEncoder codificador = new BCryptPasswordEncoder(4);

	private PasswordEncoder encoder;
	private JwtService jwtService;
	private AuthService service;

	@BeforeEach
	void preparar() {
		encoder = spy(new BCryptPasswordEncoder(4));
		jwtService = new JwtService("secreto-de-prueba-de-al-menos-32-caracteres", Duration.ofHours(1),
				new MockEnvironment());
		service = new AuthService(repository, encoder, jwtService);
	}

	private Usuario usuario(String username, Rol rol) {
		return new Usuario(1L, username, codificador.encode(CLAVE), rol, EstadoUsuario.ACTIVO);
	}

	private LoginRequest datos(String username, String password) {
		LoginRequest datos = new LoginRequest();
		datos.setUsername(username);
		datos.setPassword(password);
		return datos;
	}

	private void falla(String username, String password) {
		assertThatThrownBy(() -> service.login(datos(username, password)))
				.isInstanceOf(CredencialesInvalidasException.class);
	}

	@Test
	void conCredencialesCorrectasDevuelveElUsuarioYUnTokenValido() {
		when(repository.findByUsername("ana")).thenReturn(Optional.of(usuario("ana", Rol.ADMIN)));

		AuthService.Sesion sesion = service.login(datos("ana", CLAVE));

		assertThat(sesion.usuario()).isEqualTo(new UsuarioResponse("ana", Rol.ADMIN));
		assertThat(jwtService.decoder().decode(sesion.token()).getSubject()).isEqualTo("ana");
		assertThat(jwtService.decoder().decode(sesion.token()).getClaimAsString("rol")).isEqualTo("ADMIN");
	}

	@Test
	void ignoraMayusculasYEspaciosEnElUsuario() {
		when(repository.findByUsername("ana")).thenReturn(Optional.of(usuario("ana", Rol.USUARIO)));

		AuthService.Sesion sesion = service.login(datos("  ANA ", CLAVE));

		assertThat(sesion.usuario().username()).isEqualTo("ana");
	}

	@Test
	void rechazaUnaContraseniaIncorrecta() {
		when(repository.findByUsername("ana")).thenReturn(Optional.of(usuario("ana", Rol.ADMIN)));

		falla("ana", "otra-clave-123");
	}

	@Test
	void tambienRechazaUnUsuarioQueNoExiste() {
		when(repository.findByUsername("fantasma")).thenReturn(Optional.empty());

		falla("fantasma", CLAVE);
	}

	@Test
	void conUnUsuarioInexistenteIgualCompruebaUnHashParaTardarLoMismo() {
		when(repository.findByUsername("fantasma")).thenReturn(Optional.empty());

		falla("fantasma", CLAVE);

		// Si no comparara nada, responder más rápido delataría qué usuarios no existen.
		verify(encoder).matches(eq(CLAVE), anyString());
	}

	@Test
	void elMensajeDeErrorEsElMismoParaUsuarioInexistenteYContraseniaIncorrecta() {
		when(repository.findByUsername("ana")).thenReturn(Optional.of(usuario("ana", Rol.ADMIN)));
		when(repository.findByUsername("fantasma")).thenReturn(Optional.empty());

		Throwable porClave = org.assertj.core.api.Assertions
				.catchThrowable(() -> service.login(datos("ana", "otra-clave-123")));
		Throwable porUsuario = org.assertj.core.api.Assertions
				.catchThrowable(() -> service.login(datos("fantasma", CLAVE)));

		assertThat(porClave).hasMessage(porUsuario.getMessage());
	}

	@Test
	void despuesDeCincoFallosBloqueaAlUsuarioAunqueLaContraseniaSeaCorrecta() {
		when(repository.findByUsername("ana")).thenReturn(Optional.of(usuario("ana", Rol.ADMIN)));

		for (int i = 0; i < 5; i++) {
			falla("ana", "otra-clave-123");
		}

		assertThatThrownBy(() -> service.login(datos("ana", CLAVE)))
				.isInstanceOf(DemasiadosIntentosException.class);
		// El sexto intento ni siquiera consulta la base.
		verify(repository, times(5)).findByUsername("ana");
	}

	@Test
	void conCuatroFallosTodaviaDejaEntrar() {
		when(repository.findByUsername("ana")).thenReturn(Optional.of(usuario("ana", Rol.ADMIN)));

		for (int i = 0; i < 4; i++) {
			falla("ana", "otra-clave-123");
		}

		assertThat(service.login(datos("ana", CLAVE)).usuario().username()).isEqualTo("ana");
	}

	@Test
	void elBloqueoEsPorUsuarioYNoAfectaALosDemas() {
		when(repository.findByUsername("ana")).thenReturn(Optional.of(usuario("ana", Rol.ADMIN)));
		when(repository.findByUsername("beto")).thenReturn(Optional.of(usuario("beto", Rol.USUARIO)));
		for (int i = 0; i < 5; i++) {
			falla("ana", "otra-clave-123");
		}

		assertThat(service.login(datos("beto", CLAVE)).usuario().username()).isEqualTo("beto");
	}

	@Test
	void unLoginCorrectoReiniciaElContadorDeFallos() {
		when(repository.findByUsername("ana")).thenReturn(Optional.of(usuario("ana", Rol.ADMIN)));

		for (int i = 0; i < 4; i++) {
			falla("ana", "otra-clave-123");
		}
		service.login(datos("ana", CLAVE));
		for (int i = 0; i < 4; i++) {
			falla("ana", "otra-clave-123");
		}

		// Sin el reinicio ya serían 8 fallos y estaría bloqueado.
		assertThat(service.login(datos("ana", CLAVE)).usuario().username()).isEqualTo("ana");
	}

	@Test
	void escribirElUsuarioDeOtraFormaNoPermiteEvitarElBloqueo() {
		when(repository.findByUsername("ana")).thenReturn(Optional.of(usuario("ana", Rol.ADMIN)));
		String[] variantes = { "ANA", " ana", "Ana ", "aNa", "ana" };

		for (String variante : variantes) {
			falla(variante, "otra-clave-123");
		}

		assertThatThrownBy(() -> service.login(datos("ANA", CLAVE))).isInstanceOf(DemasiadosIntentosException.class);
	}

	@Test
	void normalizarDejaElUsuarioEnMinusculasYSinEspacios() {
		assertThat(AuthService.normalizar("  Admin ")).isEqualTo("admin");
		assertThat(AuthService.normalizar("SANTIAGO")).isEqualTo("santiago");
	}

	@Test
	void unaCuentaPendienteNoEntraAunqueLaContraseniaSeaCorrecta() {
		Usuario pendiente = usuario("ana", Rol.USUARIO);
		pendiente.setEstado(EstadoUsuario.PENDIENTE);
		when(repository.findByUsername("ana")).thenReturn(Optional.of(pendiente));

		assertThatThrownBy(() -> service.login(datos("ana", CLAVE))).isInstanceOf(CuentaPendienteException.class);
	}

	@Test
	void conUnaContraseniaIncorrectaUnaCuentaPendienteNoRevelaQueExiste() {
		Usuario pendiente = usuario("ana", Rol.USUARIO);
		pendiente.setEstado(EstadoUsuario.PENDIENTE);
		when(repository.findByUsername("ana")).thenReturn(Optional.of(pendiente));

		assertThatThrownBy(() -> service.login(datos("ana", "otra-clave-1")))
				.isInstanceOf(CredencialesInvalidasException.class);
	}

	@Test
	void yoDevuelveElRolActualDeLaBase() {
		when(repository.findByUsername("ana")).thenReturn(Optional.of(usuario("ana", Rol.ADMIN)));

		assertThat(service.yo("ana")).isEqualTo(new UsuarioResponse("ana", Rol.ADMIN));
	}

	@Test
	void yoRechazaAUnUsuarioEliminadoOPendiente() {
		when(repository.findByUsername("fantasma")).thenReturn(Optional.empty());
		Usuario pendiente = usuario("ana", Rol.USUARIO);
		pendiente.setEstado(EstadoUsuario.PENDIENTE);
		when(repository.findByUsername("ana")).thenReturn(Optional.of(pendiente));

		assertThatThrownBy(() -> service.yo("fantasma")).isInstanceOf(CredencialesInvalidasException.class);
		assertThatThrownBy(() -> service.yo("ana")).isInstanceOf(CredencialesInvalidasException.class);
	}

	@Test
	void unaCuentaSinVerificarElMailNoEntraAunqueLaContraseniaSeaCorrecta() {
		Usuario sinVerificar = usuario("ana", Rol.USUARIO);
		sinVerificar.setEstado(EstadoUsuario.SIN_VERIFICAR);
		when(repository.findByUsername("ana")).thenReturn(Optional.of(sinVerificar));

		assertThatThrownBy(() -> service.login(datos("ana", CLAVE)))
				.isInstanceOf(com.proyecto.pipo.exception.MailSinVerificarException.class);
	}

}
