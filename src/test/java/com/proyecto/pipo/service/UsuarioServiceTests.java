package com.proyecto.pipo.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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

import com.proyecto.pipo.dto.RegistroRequest;
import com.proyecto.pipo.dto.UsuarioAdminResponse;
import com.proyecto.pipo.dto.UsuarioResponse;
import com.proyecto.pipo.exception.DemasiadasSolicitudesException;
import com.proyecto.pipo.exception.OperacionNoPermitidaException;
import com.proyecto.pipo.exception.UsuarioExistenteException;
import com.proyecto.pipo.exception.UsuarioNoEncontradoException;
import com.proyecto.pipo.model.EstadoUsuario;
import com.proyecto.pipo.model.Rol;
import com.proyecto.pipo.model.Usuario;
import com.proyecto.pipo.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTests {

	@Mock
	private UsuarioRepository repository;

	private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);
	private UsuarioService service;

	@BeforeEach
	void preparar() {
		service = new UsuarioService(repository, encoder);
	}

	private static RegistroRequest registro(String username, String password) {
		RegistroRequest datos = new RegistroRequest();
		datos.setUsername(username);
		datos.setPassword(password);
		return datos;
	}

	private static Usuario usuario(long id, String username, Rol rol, EstadoUsuario estado) {
		return new Usuario(id, username, "hash", rol, estado);
	}

	// --- Registro ---

	@Test
	void registrarCreaUnUsuarioPendienteConRolUsuario() {
		when(repository.findByUsername("ana")).thenReturn(Optional.empty());
		when(repository.saveAndFlush(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

		UsuarioResponse respuesta = service.registrar(registro("  Ana ", "clave-segura-1"));

		ArgumentCaptor<Usuario> guardado = ArgumentCaptor.forClass(Usuario.class);
		verify(repository).saveAndFlush(guardado.capture());
		assertThat(guardado.getValue().getUsername()).isEqualTo("ana");
		assertThat(guardado.getValue().getRol()).isEqualTo(Rol.USUARIO);
		assertThat(guardado.getValue().getEstado()).isEqualTo(EstadoUsuario.PENDIENTE);
		assertThat(respuesta).isEqualTo(new UsuarioResponse("ana", Rol.USUARIO));
	}

	@Test
	void registrarGuardaUnHashYNuncaLaContraseniaEnClaro() {
		when(repository.findByUsername("ana")).thenReturn(Optional.empty());
		when(repository.saveAndFlush(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

		service.registrar(registro("ana", "clave-segura-1"));

		ArgumentCaptor<Usuario> guardado = ArgumentCaptor.forClass(Usuario.class);
		verify(repository).saveAndFlush(guardado.capture());
		assertThat(guardado.getValue().getPasswordHash()).isNotEqualTo("clave-segura-1");
		assertThat(encoder.matches("clave-segura-1", guardado.getValue().getPasswordHash())).isTrue();
	}

	@Test
	void registrarRechazaUnNombreYaUsado() {
		when(repository.findByUsername("ana")).thenReturn(Optional.of(usuario(1, "ana", Rol.USUARIO, EstadoUsuario.ACTIVO)));

		assertThatThrownBy(() -> service.registrar(registro("ANA", "clave-segura-1")))
				.isInstanceOf(UsuarioExistenteException.class);
		verify(repository, never()).saveAndFlush(any());
	}

	@Test
	void registrarRechazaUnNombreQueChocaEnLaBaseAlGuardar() {
		when(repository.findByUsername("ana")).thenReturn(Optional.empty());
		when(repository.saveAndFlush(any(Usuario.class))).thenThrow(new DataIntegrityViolationException("unique"));

		assertThatThrownBy(() -> service.registrar(registro("ana", "clave-segura-1")))
				.isInstanceOf(UsuarioExistenteException.class);
	}

	@Test
	void registrarSeFrenaSiYaHayDemasiadasSolicitudesPendientes() {
		when(repository.findByUsername("ana")).thenReturn(Optional.empty());
		when(repository.countByEstado(EstadoUsuario.PENDIENTE)).thenReturn((long) UsuarioService.MAX_PENDIENTES);

		assertThatThrownBy(() -> service.registrar(registro("ana", "clave-segura-1")))
				.isInstanceOf(DemasiadasSolicitudesException.class);
		verify(repository, never()).saveAndFlush(any());
	}

	// --- Listar ---

	@Test
	void listarPoneLosPendientesPrimeroYOrdenaPorNombre() {
		when(repository.findAll()).thenReturn(List.of(
				usuario(1, "zoe", Rol.ADMIN, EstadoUsuario.ACTIVO),
				usuario(2, "beto", Rol.USUARIO, EstadoUsuario.ACTIVO),
				usuario(3, "nuevo", Rol.USUARIO, EstadoUsuario.PENDIENTE)));

		List<UsuarioAdminResponse> lista = service.listar();

		assertThat(lista).extracting(UsuarioAdminResponse::username).containsExactly("nuevo", "beto", "zoe");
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

		verify(repository).delete(pendiente);
	}

	@Test
	void nadiePuedeEliminarseASiMismo() {
		when(repository.findById(1L)).thenReturn(Optional.of(usuario(1, "ana", Rol.ADMIN, EstadoUsuario.ACTIVO)));

		assertThatThrownBy(() -> service.eliminar(1L, "ana")).isInstanceOf(OperacionNoPermitidaException.class);
		verify(repository, never()).delete(any());
	}

}
