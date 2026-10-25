package com.proyecto.pipo.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.PlatformTransactionManager;

import com.proyecto.pipo.dto.RegistroRequest;
import com.proyecto.pipo.dto.UsuarioResponse;
import com.proyecto.pipo.exception.DemasiadasSolicitudesException;
import com.proyecto.pipo.exception.DemasiadosEnviosException;
import com.proyecto.pipo.exception.EmailExistenteException;
import com.proyecto.pipo.exception.UsuarioExistenteException;
import com.proyecto.pipo.mail.Correo;
import com.proyecto.pipo.mail.CorreoNoDisponibleException;
import com.proyecto.pipo.mail.NotificadorCuenta;
import com.proyecto.pipo.mail.SegundoPlano;
import com.proyecto.pipo.model.EstadoUsuario;
import com.proyecto.pipo.model.Rol;
import com.proyecto.pipo.model.TipoToken;
import com.proyecto.pipo.model.TokenUsuario;
import com.proyecto.pipo.model.Usuario;
import com.proyecto.pipo.repository.TokenUsuarioRepository;
import com.proyecto.pipo.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class RegistroServiceTests {

	@Mock
	private UsuarioRepository repository;

	@Mock
	private TokenUsuarioRepository tokensRepository;

	@Mock
	private TokenUsuarioService tokens;

	@Mock
	private Correo correo;

	private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);
	private LimiteEnvios limite = new LimiteEnvios(Duration.ZERO);
	// En el momento (asincrono = false) para poder comprobar el resultado.
	private SegundoPlano segundoPlano = new SegundoPlano(false, 100);
	private RegistroService service;

	@BeforeEach
	void preparar() {
		armarServicio();
	}

	private void armarServicio() {
		service = new RegistroService(repository, tokensRepository, tokens, encoder,
				new NotificadorCuenta(correo, "http://pipo.local/"), limite, segundoPlano,
				mock(PlatformTransactionManager.class));
	}

	private static RegistroRequest registro(String username, String email, String password) {
		RegistroRequest datos = new RegistroRequest();
		datos.setUsername(username);
		datos.setEmail(email);
		datos.setPassword(password);
		return datos;
	}

	private static Usuario usuario(long id, String username, Rol rol, EstadoUsuario estado) {
		return new Usuario(id, username, "hash", rol, estado);
	}

	private void registroLibre() {
		when(repository.findByUsername(any())).thenReturn(Optional.empty());
		when(repository.findByEmail(any())).thenReturn(Optional.empty());
	}

	private Usuario guardado() {
		ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
		verify(repository).saveAndFlush(captor.capture());
		return captor.getValue();
	}

	// --- Registro ---

	@Test
	void registrarCreaUnaCuentaSinVerificarConRolUsuarioYElMailEnMinusculas() {
		registroLibre();
		when(repository.saveAndFlush(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));
		when(tokens.crear(any(), eq(TipoToken.VERIFICACION))).thenReturn("codigo123");

		UsuarioResponse respuesta = service.registrar(registro("  Ana ", " Ana@Ejemplo.COM ", "clave-segura-1"));

		Usuario nuevo = guardado();
		assertThat(nuevo.getUsername()).isEqualTo("ana");
		assertThat(nuevo.getEmail()).isEqualTo("ana@ejemplo.com");
		assertThat(nuevo.getRol()).isEqualTo(Rol.USUARIO);
		assertThat(nuevo.getEstado()).isEqualTo(EstadoUsuario.SIN_VERIFICAR);
		assertThat(respuesta).isEqualTo(new UsuarioResponse("ana", Rol.USUARIO));
	}

	@Test
	void registrarMandaElLinkDeVerificacionAlMailIndicado() {
		registroLibre();
		when(repository.saveAndFlush(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));
		when(tokens.crear(any(), eq(TipoToken.VERIFICACION))).thenReturn("codigo123");

		service.registrar(registro("ana", "ana@ejemplo.com", "clave-segura-1"));

		ArgumentCaptor<String> texto = ArgumentCaptor.forClass(String.class);
		verify(correo).enviar(eq("ana@ejemplo.com"), any(), texto.capture());
		assertThat(texto.getValue()).contains("http://pipo.local/verificar?token=codigo123");
		assertThat(texto.getValue()).doesNotContain("clave-segura-1");
	}

	@Test
	void registrarGuardaUnHashYNuncaLaContraseniaEnClaro() {
		registroLibre();
		when(repository.saveAndFlush(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));
		when(tokens.crear(any(), any())).thenReturn("c");

		service.registrar(registro("ana", "ana@ejemplo.com", "clave-segura-1"));

		assertThat(guardado().getPasswordHash()).isNotEqualTo("clave-segura-1");
		assertThat(encoder.matches("clave-segura-1", guardado().getPasswordHash())).isTrue();
	}

	@Test
	void registrarRechazaUnNombreYaUsadoPorUnaCuentaConfirmada() {
		when(repository.findByUsername("ana")).thenReturn(Optional.of(usuario(1, "ana", Rol.USUARIO, EstadoUsuario.PENDIENTE)));
		when(repository.findByEmail(any())).thenReturn(Optional.empty());

		assertThatThrownBy(() -> service.registrar(registro("ANA", "otro@ejemplo.com", "clave-segura-1")))
				.isInstanceOf(UsuarioExistenteException.class);
		verify(correo, never()).enviar(any(), any(), any());
	}

	@Test
	void registrarRechazaUnMailYaUsadoPorUnaCuentaConfirmada() {
		when(repository.findByUsername(any())).thenReturn(Optional.empty());
		when(repository.findByEmail("ana@ejemplo.com"))
				.thenReturn(Optional.of(usuario(1, "ana", Rol.USUARIO, EstadoUsuario.ACTIVO)));

		assertThatThrownBy(() -> service.registrar(registro("nueva", "ANA@ejemplo.com", "clave-segura-1")))
				.isInstanceOf(EmailExistenteException.class);
		verify(correo, never()).enviar(any(), any(), any());
	}

	@Test
	void unaCuentaQueNuncaConfirmoElMailSePuedeVolverAPedir() {
		Usuario vieja = usuario(7, "ana", Rol.USUARIO, EstadoUsuario.SIN_VERIFICAR);
		when(repository.findByUsername("ana")).thenReturn(Optional.of(vieja));
		when(repository.findByEmail("ana@ejemplo.com")).thenReturn(Optional.of(vieja));
		when(repository.saveAndFlush(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));
		when(tokens.crear(any(), any())).thenReturn("c");

		service.registrar(registro("ana", "ana@ejemplo.com", "clave-segura-1"));

		verify(tokensRepository).deleteByUsuarioId(7L);
		verify(repository).delete(vieja);
		verify(correo).enviar(eq("ana@ejemplo.com"), any(), any());
	}

	@Test
	void registrarSeFrenaSiPidieronUnMailAHaceUnMomento() {
		limite = new LimiteEnvios(Duration.ofMinutes(1));
		limite.permitir("ana@ejemplo.com");
		armarServicio();
		registroLibre();

		assertThatThrownBy(() -> service.registrar(registro("ana", "ana@ejemplo.com", "clave-segura-1")))
				.isInstanceOf(DemasiadosEnviosException.class);
		verify(correo, never()).enviar(any(), any(), any());
	}

	@Test
	void registrarSeFrenaSiYaHayDemasiadasSolicitudesPendientes() {
		registroLibre();
		when(repository.countByEstado(EstadoUsuario.PENDIENTE)).thenReturn((long) RegistroService.MAX_PENDIENTES);

		assertThatThrownBy(() -> service.registrar(registro("ana", "ana@ejemplo.com", "clave-segura-1")))
				.isInstanceOf(DemasiadasSolicitudesException.class);
		verify(repository, never()).saveAndFlush(any());
	}

	@Test
	void registrarSeFrenaSiHayDemasiadasCuentasSinVerificar() {
		registroLibre();
		when(repository.countByEstado(EstadoUsuario.PENDIENTE)).thenReturn(0L);
		when(repository.countByEstado(EstadoUsuario.SIN_VERIFICAR)).thenReturn((long) RegistroService.MAX_SIN_VERIFICAR);

		assertThatThrownBy(() -> service.registrar(registro("ana", "ana@ejemplo.com", "clave-segura-1")))
				.isInstanceOf(DemasiadasSolicitudesException.class);
	}

	@Test
	void siElMailFallaEnSegundoPlanoLaCuentaSeDescartaSinAvisarAlCliente() {
		registroLibre();
		Usuario creado = usuario(9, "ana", Rol.USUARIO, EstadoUsuario.SIN_VERIFICAR);
		when(repository.saveAndFlush(any(Usuario.class))).thenReturn(creado);
		when(repository.findById(9L)).thenReturn(Optional.of(creado));
		when(tokens.crear(any(), any())).thenReturn("c");
		doThrow(new CorreoNoDisponibleException("caído")).when(correo).enviar(any(), any(), any());

		assertThat(service.registrar(registro("ana", "ana@ejemplo.com", "clave-segura-1")).username()).isEqualTo("ana");

		verify(tokensRepository).deleteByUsuarioId(9L);
		verify(repository).delete(creado);
	}

	@Test
	void siElMailFallaNoSeBorraUnaCuentaQueYaNoEstaSinVerificar() {
		registroLibre();
		Usuario creado = usuario(9, "ana", Rol.USUARIO, EstadoUsuario.PENDIENTE);
		when(repository.saveAndFlush(any(Usuario.class))).thenReturn(creado);
		when(repository.findById(9L)).thenReturn(Optional.of(creado));
		when(tokens.crear(any(), any())).thenReturn("c");
		doThrow(new CorreoNoDisponibleException("caído")).when(correo).enviar(any(), any(), any());

		service.registrar(registro("ana", "ana@ejemplo.com", "clave-segura-1"));

		verify(repository, never()).delete(creado);
	}

	@Test
	void conLaColaDeMailsLlenaRespondeMailNoDisponibleYNoQuedaNadaGuardado() {
		limite = new LimiteEnvios(Duration.ofMinutes(1));
		segundoPlano = mock(SegundoPlano.class);
		when(segundoPlano.ejecutar(any())).thenReturn(false);
		armarServicio();
		registroLibre();
		Usuario creado = usuario(9, "ana", Rol.USUARIO, EstadoUsuario.SIN_VERIFICAR);
		when(repository.saveAndFlush(any(Usuario.class))).thenReturn(creado);
		when(repository.findById(9L)).thenReturn(Optional.of(creado));
		when(tokens.crear(any(), any())).thenReturn("c");

		assertThatThrownBy(() -> service.registrar(registro("ana", "ana@ejemplo.com", "clave-segura-1")))
				.isInstanceOf(CorreoNoDisponibleException.class);

		verify(repository).delete(creado);
		// La cuota no se gastó: puede volver a intentarlo enseguida.
		assertThat(limite.permitir("ana@ejemplo.com")).isTrue();
	}

	@Test
	void laCuotaDeMailSoloSeGastaSiElEnvioFueAceptado() {
		limite = new LimiteEnvios(Duration.ofMinutes(1));
		armarServicio();
		registroLibre();
		when(repository.saveAndFlush(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));
		when(tokens.crear(any(), any())).thenReturn("c");

		service.registrar(registro("ana", "ana@ejemplo.com", "clave-segura-1"));

		assertThat(limite.permitir("ana@ejemplo.com")).isFalse();
	}

	@Test
	void siElGuardadoFallaSeDevuelveLaCuotaDelMail() {
		limite = new LimiteEnvios(Duration.ofMinutes(1));
		armarServicio();
		registroLibre();
		when(repository.saveAndFlush(any(Usuario.class))).thenThrow(new DataIntegrityViolationException("unique"));

		assertThatThrownBy(() -> service.registrar(registro("ana", "ana@ejemplo.com", "clave-segura-1")))
				.isInstanceOf(UsuarioExistenteException.class);

		assertThat(limite.permitir("ana@ejemplo.com")).isTrue();
	}

	@Test
	void registrarRechazaUnNombreQueChocaEnLaBaseAlGuardar() {
		registroLibre();
		when(repository.saveAndFlush(any(Usuario.class))).thenThrow(new DataIntegrityViolationException("unique"));

		assertThatThrownBy(() -> service.registrar(registro("ana", "ana@ejemplo.com", "clave-segura-1")))
				.isInstanceOf(UsuarioExistenteException.class);
		verify(correo, never()).enviar(any(), any(), any());
	}

	@Test
	void antesDeRegistrarSeBorranLasCuentasSinVerificarCuyoLinkVencio() {
		registroLibre();
		Usuario abandonada = usuario(3, "vieja", Rol.USUARIO, EstadoUsuario.SIN_VERIFICAR);
		Usuario confirmada = usuario(4, "otra", Rol.USUARIO, EstadoUsuario.PENDIENTE);
		TokenUsuario t1 = new TokenUsuario(1L, abandonada, TipoToken.VERIFICACION, "h1", 1L);
		TokenUsuario t2 = new TokenUsuario(2L, confirmada, TipoToken.VERIFICACION, "h2", 1L);
		when(tokensRepository.findByTipoAndVenceEnBefore(eq(TipoToken.VERIFICACION), anyLong()))
				.thenReturn(List.of(t1, t2));
		when(repository.saveAndFlush(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));
		when(tokens.crear(any(), any())).thenReturn("c");

		service.registrar(registro("ana", "ana@ejemplo.com", "clave-segura-1"));

		verify(repository).delete(abandonada);
		verify(repository, never()).delete(confirmada);
	}

}
