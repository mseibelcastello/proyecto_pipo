package com.proyecto.pipo.service;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.proyecto.pipo.dto.UsuarioAdminResponse;
import com.proyecto.pipo.exception.OperacionNoPermitidaException;
import com.proyecto.pipo.exception.UsuarioNoEncontradoException;
import com.proyecto.pipo.model.EstadoUsuario;
import com.proyecto.pipo.model.Rol;
import com.proyecto.pipo.model.TipoToken;
import com.proyecto.pipo.model.Usuario;
import com.proyecto.pipo.repository.TokenUsuarioRepository;
import com.proyecto.pipo.repository.UsuarioRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

// Lo que hace el administrador con los usuarios: listar, aceptar, cambiar el rol, eliminar.
@Slf4j
@Service
@RequiredArgsConstructor
public class UsuarioAdminService {

	private final UsuarioRepository repository;
	private final TokenUsuarioRepository tokensRepository;

	// Todos los usuarios, en el orden en que el administrador los atiende: primero las solicitudes que esperan su
	// aceptación (PENDIENTE), después los mails enviados que todavía no se confirmaron (SIN_VERIFICAR, con la fecha en
	// que vence su link) y al final los que ya pueden entrar (ACTIVO). Dentro de cada grupo, por nombre.
	@Transactional(readOnly = true)
	public List<UsuarioAdminResponse> listar() {
		Map<Long, Long> vencimientos = new HashMap<>();
		tokensRepository.findByTipo(TipoToken.VERIFICACION)
				.forEach(token -> vencimientos.put(token.getUsuario().getId(), token.getVenceEn()));

		return repository.findAll().stream()
				.sorted(Comparator.comparingInt((Usuario u) -> ordenDeAtencion(u.getEstado()))
						.thenComparing(Usuario::getUsername))
				.map(usuario -> UsuarioAdminResponse.de(usuario,
						usuario.getEstado() == EstadoUsuario.SIN_VERIFICAR ? vencimientos.get(usuario.getId()) : null))
				.toList();
	}

	private static int ordenDeAtencion(EstadoUsuario estado) {
		return switch (estado) {
			case PENDIENTE -> 0;
			case SIN_VERIFICAR -> 1;
			case ACTIVO -> 2;
		};
	}

	@Transactional
	public UsuarioAdminResponse aceptar(Long id, Rol rol) {
		Usuario usuario = buscar(id);
		if (usuario.getEstado() == EstadoUsuario.SIN_VERIFICAR) {
			throw new OperacionNoPermitidaException("Esa persona todavía no confirmó su mail");
		}
		if (usuario.getEstado() != EstadoUsuario.PENDIENTE) {
			throw new OperacionNoPermitidaException("Ese usuario ya estaba aceptado");
		}
		usuario.setEstado(EstadoUsuario.ACTIVO);
		usuario.setRol(rol);
		log.info("Usuario id={} aceptado con rol {}", id, rol);
		return UsuarioAdminResponse.de(repository.save(usuario));
	}

	// quienActua es el administrador que hace el cambio. No puede cambiar su propio rol: así siempre queda
	// al menos un administrador.
	@Transactional
	public UsuarioAdminResponse cambiarRol(Long id, Rol rol, String quienActua) {
		Usuario usuario = buscar(id);
		if (esElMismo(usuario, quienActua)) {
			throw new OperacionNoPermitidaException("No podés cambiar tu propio rol");
		}
		if (usuario.getEstado() != EstadoUsuario.ACTIVO) {
			throw new OperacionNoPermitidaException("Primero hay que aceptar la solicitud");
		}
		usuario.setRol(rol);
		// Un token emitido con el rol anterior no debe seguir abierto (aunque el rol se relee, la sesión se cierra).
		usuario.cerrarSesiones();
		log.info("Usuario id={} ahora tiene rol {}", id, rol);
		return UsuarioAdminResponse.de(repository.save(usuario));
	}

	// Sirve tanto para eliminar a un usuario como para rechazar una solicitud pendiente.
	@Transactional
	public void eliminar(Long id, String quienActua) {
		Usuario usuario = buscar(id);
		if (esElMismo(usuario, quienActua)) {
			throw new OperacionNoPermitidaException("No podés eliminar tu propio usuario");
		}
		borrarCompleto(usuario);
		log.info("Usuario id={} eliminado", id);
	}

	private void borrarCompleto(Usuario usuario) {
		tokensRepository.deleteByUsuarioId(usuario.getId());
		repository.delete(usuario);
	}

	private Usuario buscar(Long id) {
		return repository.findById(id).orElseThrow(() -> new UsuarioNoEncontradoException(id));
	}

	private static boolean esElMismo(Usuario usuario, String username) {
		return usuario.getUsername().equals(username);
	}

}
