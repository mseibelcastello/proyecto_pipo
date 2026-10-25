package com.proyecto.pipo.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.proyecto.pipo.dto.UsuarioAdminResponse;
import com.proyecto.pipo.exception.OperacionNoPermitidaException;
import com.proyecto.pipo.exception.UsuarioNoEncontradoException;
import com.proyecto.pipo.model.EstadoUsuario;
import com.proyecto.pipo.model.Rol;
import com.proyecto.pipo.model.TipoToken;
import com.proyecto.pipo.model.TokenUsuario;
import com.proyecto.pipo.model.Usuario;
import com.proyecto.pipo.repository.TokenUsuarioRepository;
import com.proyecto.pipo.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class UsuarioAdminServiceTests {

	@Mock
	private UsuarioRepository repository;

	@Mock
	private TokenUsuarioRepository tokensRepository;

	@InjectMocks
	private UsuarioAdminService service;

	private static Usuario usuario(long id, String username, Rol rol, EstadoUsuario estado) {
		return new Usuario(id, username, "hash", rol, estado);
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
	void cambiarElRolCierraLasSesionesAbiertasDeEsaPersona() {
		Usuario beto = usuario(2, "beto", Rol.USUARIO, EstadoUsuario.ACTIVO);
		when(repository.findById(2L)).thenReturn(Optional.of(beto));
		when(repository.save(beto)).thenReturn(beto);

		service.cambiarRol(2L, Rol.ADMIN, "ana");

		assertThat(beto.getVersionSesion()).isEqualTo(1);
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
