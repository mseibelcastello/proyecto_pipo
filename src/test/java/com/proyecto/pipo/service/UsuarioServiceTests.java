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
import com.proyecto.pipo.dto.UsuarioAdminResponse;
import com.proyecto.pipo.dto.UsuarioResponse;
import com.proyecto.pipo.exception.DemasiadasSolicitudesException;
import com.proyecto.pipo.exception.DemasiadosEnviosException;
import com.proyecto.pipo.exception.EmailExistenteException;
import com.proyecto.pipo.exception.OperacionNoPermitidaException;
import com.proyecto.pipo.exception.UsuarioExistenteException;
import com.proyecto.pipo.exception.UsuarioNoEncontradoException;
import com.proyecto.pipo.mail.Correo;
import com.proyecto.pipo.mail.CorreoNoDisponibleException;
import com.proyecto.pipo.model.EstadoUsuario;
import com.proyecto.pipo.model.Rol;
import com.proyecto.pipo.model.TipoToken;
import com.proyecto.pipo.model.TokenUsuario;
import com.proyecto.pipo.model.Usuario;
import com.proyecto.pipo.repository.TokenUsuarioRepository;
import com.proyecto.pipo.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTests {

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
	private UsuarioService service;

	@BeforeEach
	void preparar() {
		armarServicio();
	}

	private void armarServicio() {
		service = new UsuarioService(repository, tokensRepository, tokens, encoder, correo, limite,
				mock(PlatformTransactionManager.class), "http://pipo.local/");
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
		when(repository.countByEstado(EstadoUsuario.PENDIENTE)).thenReturn((long) UsuarioService.MAX_PENDIENTES);

		assertThatThrownBy(() -> service.registrar(registro("ana", "ana@ejemplo.com", "clave-segura-1")))
				.isInstanceOf(DemasiadasSolicitudesException.class);
		verify(repository, never()).saveAndFlush(any());
	}

	@Test
	void registrarSeFrenaSiHayDemasiadasCuentasSinVerificar() {
		registroLibre();
		when(repository.countByEstado(EstadoUsuario.PENDIENTE)).thenReturn(0L);
		when(repository.countByEstado(EstadoUsuario.SIN_VERIFICAR)).thenReturn((long) UsuarioService.MAX_SIN_VERIFICAR);

		assertThatThrownBy(() -> service.registrar(registro("ana", "ana@ejemplo.com", "clave-segura-1")))
				.isInstanceOf(DemasiadasSolicitudesException.class);
	}

	@Test
	void siNoSePuedeMandarElMailNoQuedaNadaGuardado() {
		registroLibre();
		Usuario creado = usuario(9, "ana", Rol.USUARIO, EstadoUsuario.SIN_VERIFICAR);
		when(repository.saveAndFlush(any(Usuario.class))).thenReturn(creado);
		when(tokens.crear(any(), any())).thenReturn("c");
		doThrow(new CorreoNoDisponibleException("caído")).when(correo).enviar(any(), any(), any());

		assertThatThrownBy(() -> service.registrar(registro("ana", "ana@ejemplo.com", "clave-segura-1")))
				.isInstanceOf(CorreoNoDisponibleException.class);

		verify(tokensRepository).deleteByUsuarioId(9L);
		verify(repository).delete(creado);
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

	// --- Listar ---

	@Test
	void listarPoneLasSolicitudesPrimeroLuegoLosMailsSinConfirmarYAlFinalLosActivos() {
		when(repository.findAll()).thenReturn(List.of(
				usuario(1, "zoe", Rol.ADMIN, EstadoUsuario.ACTIVO),
				usuario(2, "beto", Rol.USUARIO, EstadoUsuario.ACTIVO),
				usuario(3, "nuevo", Rol.USUARIO, EstadoUsuario.PENDIENTE),
				usuario(4, "sin-confirmar", Rol.USUARIO, EstadoUsuario.SIN_VERIFICAR)));

		List<UsuarioAdminResponse> lista = service.listar();

		assertThat(lista).extracting(UsuarioAdminResponse::username)
				.containsExactly("nuevo", "sin-confirmar", "beto", "zoe");
	}

	@Test
	void listarDiceCuandoVenceElLinkDeQuienNoConfirmoElMail() {
		Usuario sinConfirmar = usuario(4, "sin-confirmar", Rol.USUARIO, EstadoUsuario.SIN_VERIFICAR);
		Usuario pendiente = usuario(3, "nuevo", Rol.USUARIO, EstadoUsuario.PENDIENTE);
		when(repository.findAll()).thenReturn(List.of(sinConfirmar, pendiente));
		when(tokensRepository.findByTipo(TipoToken.VERIFICACION)).thenReturn(List.of(
				new TokenUsuario(1L, sinConfirmar, TipoToken.VERIFICACION, "h1", 123_456L),
				new TokenUsuario(2L, pendiente, TipoToken.VERIFICACION, "h2", 999L)));

		List<UsuarioAdminResponse> lista = service.listar();

		assertThat(lista).extracting(UsuarioAdminResponse::venceEn).containsExactly(null, 123_456L);
	}

	@Test
	void listarMuestraElMailDeCadaUsuario() {
		when(repository.findAll()).thenReturn(List.of(
				new Usuario(4L, "ana", "hash", "ana@ejemplo.com", Rol.USUARIO, EstadoUsuario.SIN_VERIFICAR)));

		assertThat(service.listar().get(0).email()).isEqualTo("ana@ejemplo.com");
	}

	// --- Aceptar ---

	@Test
	void aceptarActivaLaCuentaYLeDaElRolElegido() {
		Usuario pendiente = usuario(3, "nuevo", Rol.USUARIO, EstadoUsuario.PENDIENTE);
		when(repository.findById(3L)).thenReturn(Optional.of(pendiente));
		when(repository.save(pendiente)).thenReturn(pendiente);

		UsuarioAdminResponse respuesta = service.aceptar(3L, Rol.ADMIN);

		assertThat(respuesta.estado()).isEqualTo(EstadoUsuario.ACTIVO);
		assertThat(respuesta.rol()).isEqualTo(Rol.ADMIN);
	}

	@Test
	void aceptarUnaCuentaQueNoConfirmoElMailEsUnError() {
		when(repository.findById(4L)).thenReturn(Optional.of(usuario(4, "x", Rol.USUARIO, EstadoUsuario.SIN_VERIFICAR)));

		assertThatThrownBy(() -> service.aceptar(4L, Rol.USUARIO))
				.isInstanceOf(OperacionNoPermitidaException.class)
				.hasMessageContaining("mail");
	}

	@Test
	void aceptarUnaCuentaYaActivaEsUnError() {
		when(repository.findById(2L)).thenReturn(Optional.of(usuario(2, "beto", Rol.USUARIO, EstadoUsuario.ACTIVO)));

		assertThatThrownBy(() -> service.aceptar(2L, Rol.ADMIN)).isInstanceOf(OperacionNoPermitidaException.class);
	}

	@Test
	void aceptarUnIdQueNoExisteEsUnError() {
		when(repository.findById(99L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> service.aceptar(99L, Rol.USUARIO)).isInstanceOf(UsuarioNoEncontradoException.class);
	}

	// --- Cambiar rol ---

	@Test
	void cambiarRolActualizaElRolDeOtroUsuario() {
		Usuario beto = usuario(2, "beto", Rol.USUARIO, EstadoUsuario.ACTIVO);
		when(repository.findById(2L)).thenReturn(Optional.of(beto));
		when(repository.save(beto)).thenReturn(beto);

		assertThat(service.cambiarRol(2L, Rol.ADMIN, "ana").rol()).isEqualTo(Rol.ADMIN);
	}

	@Test
	void nadiePuedeCambiarSuPropioRol() {
		when(repository.findById(1L)).thenReturn(Optional.of(usuario(1, "ana", Rol.ADMIN, EstadoUsuario.ACTIVO)));

		assertThatThrownBy(() -> service.cambiarRol(1L, Rol.USUARIO, "ana"))
				.isInstanceOf(OperacionNoPermitidaException.class)
				.hasMessageContaining("propio rol");
		verify(repository, never()).save(any());
	}

	@Test
	void noSeCambiaElRolDeUnaSolicitudPendiente() {
		when(repository.findById(3L)).thenReturn(Optional.of(usuario(3, "nuevo", Rol.USUARIO, EstadoUsuario.PENDIENTE)));

		assertThatThrownBy(() -> service.cambiarRol(3L, Rol.ADMIN, "ana"))
				.isInstanceOf(OperacionNoPermitidaException.class);
	}

	// --- Eliminar ---

	@Test
	void eliminarBorraAOtroUsuarioYTambienRechazaSolicitudes() {
		Usuario pendiente = usuario(3, "nuevo", Rol.USUARIO, EstadoUsuario.PENDIENTE);
		when(repository.findById(3L)).thenReturn(Optional.of(pendiente));

		service.eliminar(3L, "ana");

		verify(tokensRepository).deleteByUsuarioId(3L);
		verify(repository).delete(pendiente);
	}

	@Test
	void nadiePuedeEliminarseASiMismo() {
		when(repository.findById(1L)).thenReturn(Optional.of(usuario(1, "ana", Rol.ADMIN, EstadoUsuario.ACTIVO)));

		assertThatThrownBy(() -> service.eliminar(1L, "ana")).isInstanceOf(OperacionNoPermitidaException.class);
		verify(repository, never()).delete(any());
	}

}
