package com.proyecto.pipo.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.proyecto.pipo.exception.TokenInvalidoException;
import com.proyecto.pipo.mail.Correo;
import com.proyecto.pipo.mail.NotificadorCuenta;
import com.proyecto.pipo.mail.SegundoPlano;
import com.proyecto.pipo.model.EstadoUsuario;
import com.proyecto.pipo.model.Rol;
import com.proyecto.pipo.model.TipoToken;
import com.proyecto.pipo.model.Usuario;
import com.proyecto.pipo.repository.TokenUsuarioRepository;
import com.proyecto.pipo.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class CuentaServiceTests {

	@Mock
	private UsuarioRepository repository;

	@Mock
	private TokenUsuarioRepository tokensRepository;

	@Mock
	private TokenUsuarioService tokens;

	@Mock
	private Correo correo;

	private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);
	private CuentaService service;

	@BeforeEach
	void preparar() {
		// Segundo plano en el momento (asincrono = false) para poder comprobar el resultado.
		service = new CuentaService(repository, tokensRepository, tokens, encoder,
				new NotificadorCuenta(correo, "http://pipo.local"), new LimiteEnvios(Duration.ZERO),
				new SegundoPlano(false, 100));
	}

	private static Usuario usuario(EstadoUsuario estado) {
		return new Usuario(1L, "ana", "hash-viejo", "ana@ejemplo.com", Rol.USUARIO, estado);
	}

	// --- Confirmar el mail ---

	@Test
	void confirmarElMailPasaLaCuentaAPendiente() {
		Usuario ana = usuario(EstadoUsuario.SIN_VERIFICAR);
		when(tokens.consumir("codigo", TipoToken.VERIFICACION)).thenReturn(ana);

		service.verificarMail("codigo");

		assertThat(ana.getEstado()).isEqualTo(EstadoUsuario.PENDIENTE);
		verify(repository).save(ana);
	}

	@Test
	void confirmarElMailNoCambiaUnaCuentaQueYaEstabaActiva() {
		Usuario ana = usuario(EstadoUsuario.ACTIVO);
		when(tokens.consumir("codigo", TipoToken.VERIFICACION)).thenReturn(ana);

		service.verificarMail("codigo");

		assertThat(ana.getEstado()).isEqualTo(EstadoUsuario.ACTIVO);
		verify(repository, never()).save(any());
	}

	// --- Olvidé mi contraseña ---

	@Test
	void olvideLaClaveMandaElLinkAlMailDeLaCuenta() {
		when(repository.findByEmail("ana@ejemplo.com")).thenReturn(Optional.of(usuario(EstadoUsuario.ACTIVO)));
		when(tokens.crear(any(), eq(TipoToken.RECUPERACION))).thenReturn("codigo-rec");

		service.olvideLaClave("  ANA@ejemplo.com ");

		ArgumentCaptor<String> texto = ArgumentCaptor.forClass(String.class);
		verify(correo).enviar(eq("ana@ejemplo.com"), any(), texto.capture());
		assertThat(texto.getValue()).contains("http://pipo.local/restablecer?token=codigo-rec");
	}

	@Test
	void olvideLaClaveConUnMailDesconocidoNoMandaNadaNiFalla() {
		when(repository.findByEmail("nadie@ejemplo.com")).thenReturn(Optional.empty());

		service.olvideLaClave("nadie@ejemplo.com");

		verify(correo, never()).enviar(any(), any(), any());
		verify(tokens, never()).crear(any(), any());
	}

	@Test
	void olvideLaClaveNoLeEscribeAUnaCuentaQueNuncaConfirmoElMail() {
		when(repository.findByEmail("ana@ejemplo.com")).thenReturn(Optional.of(usuario(EstadoUsuario.SIN_VERIFICAR)));

		service.olvideLaClave("ana@ejemplo.com");

		verify(correo, never()).enviar(any(), any(), any());
	}

	@Test
	void unErrorAlEnviarNoSeNotaDesdeAfuera() {
		when(repository.findByEmail("ana@ejemplo.com")).thenReturn(Optional.of(usuario(EstadoUsuario.ACTIVO)));
		when(tokens.crear(any(), any())).thenReturn("c");
		org.mockito.Mockito.doThrow(new RuntimeException("smtp caído")).when(correo).enviar(any(), any(), any());

		service.olvideLaClave("ana@ejemplo.com");
	}

	@Test
	void pedirDosVecesSeguidasSoloMandaUnMail() {
		CuentaService conLimite = new CuentaService(repository, tokensRepository, tokens, encoder,
				new NotificadorCuenta(correo, "http://pipo.local"), new LimiteEnvios(Duration.ofMinutes(1)),
				new SegundoPlano(false, 100));
		when(repository.findByEmail("ana@ejemplo.com")).thenReturn(Optional.of(usuario(EstadoUsuario.ACTIVO)));
		when(tokens.crear(any(), any())).thenReturn("c");

		conLimite.olvideLaClave("ana@ejemplo.com");
		conLimite.olvideLaClave("ana@ejemplo.com");

		verify(correo, org.mockito.Mockito.times(1)).enviar(any(), any(), any());
	}

	// --- Olvidé mi usuario ---

	@Test
	void olvideElUsuarioMandaElNombreDeUsuarioPeroNoLaContrasenia() {
		when(repository.findByEmail("ana@ejemplo.com")).thenReturn(Optional.of(usuario(EstadoUsuario.PENDIENTE)));

		service.olvideElUsuario("ana@ejemplo.com");

		ArgumentCaptor<String> texto = ArgumentCaptor.forClass(String.class);
		verify(correo).enviar(eq("ana@ejemplo.com"), any(), texto.capture());
		assertThat(texto.getValue()).contains("ana").doesNotContain("hash-viejo");
	}

	@Test
	void olvideElUsuarioConUnMailDesconocidoNoMandaNada() {
		when(repository.findByEmail("nadie@ejemplo.com")).thenReturn(Optional.empty());

		service.olvideElUsuario("nadie@ejemplo.com");

		verify(correo, never()).enviar(any(), any(), any());
	}

	// --- Restablecer la contraseña ---

	@Test
	void restablecerCambiaLaContraseniaYGastaTodosLosLinks() {
		Usuario ana = usuario(EstadoUsuario.ACTIVO);
		when(tokens.consumir("codigo", TipoToken.RECUPERACION)).thenReturn(ana);

		service.restablecerClave("codigo", "clave-nueva-123");

		assertThat(encoder.matches("clave-nueva-123", ana.getPasswordHash())).isTrue();
		verify(repository).save(ana);
		verify(tokensRepository).deleteByUsuarioId(1L);
	}

	@Test
	void restablecerCierraLasSesionesAbiertas() {
		Usuario ana = usuario(EstadoUsuario.ACTIVO);
		when(tokens.consumir("codigo", TipoToken.RECUPERACION)).thenReturn(ana);

		service.restablecerClave("codigo", "clave-nueva-123");

		assertThat(ana.getVersionSesion()).isEqualTo(1);
	}

	@Test
	void restablecerConUnLinkInvalidoFalla() {
		when(tokens.consumir("malo", TipoToken.RECUPERACION)).thenThrow(new TokenInvalidoException());

		assertThatThrownBy(() -> service.restablecerClave("malo", "clave-nueva-123"))
				.isInstanceOf(TokenInvalidoException.class);
		verify(repository, never()).save(any());
	}

	@Test
	void restablecerNoSirveParaUnaCuentaSinVerificar() {
		when(tokens.consumir("codigo", TipoToken.RECUPERACION)).thenReturn(usuario(EstadoUsuario.SIN_VERIFICAR));

		assertThatThrownBy(() -> service.restablecerClave("codigo", "clave-nueva-123"))
				.isInstanceOf(TokenInvalidoException.class);
	}

}
