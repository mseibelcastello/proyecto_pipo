package com.proyecto.pipo.service;

import java.util.Comparator;
import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

// Registro de usuarios nuevos (quedan PENDIENTES) y administración: aceptar, cambiar el rol, eliminar.
// Los logs llevan ids y no nombres de usuario (los escribe quien se registra).
@Slf4j
@Service
@RequiredArgsConstructor
public class UsuarioService {

	// Cualquiera puede registrarse, así que se limita cuántas solicitudes pueden esperar a la vez:
	// evita que alguien llene la base de cuentas pendientes.
	static final int MAX_PENDIENTES = 50;

	private final UsuarioRepository repository;
	private final PasswordEncoder passwordEncoder;

	// El usuario nuevo siempre entra como USUARIO pendiente: el rol lo decide el administrador al aceptarlo.
	@Transactional
	public UsuarioResponse registrar(RegistroRequest datos) {
		String username = AuthService.normalizar(datos.getUsername());
		if (repository.findByUsername(username).isPresent()) {
			throw new UsuarioExistenteException();
		}
		if (repository.countByEstado(EstadoUsuario.PENDIENTE) >= MAX_PENDIENTES) {
			log.warn("Registro rechazado: ya hay {} solicitudes pendientes", MAX_PENDIENTES);
			throw new DemasiadasSolicitudesException();
		}

		try {
			Usuario nuevo = repository.saveAndFlush(
					new Usuario(null, username, passwordEncoder.encode(datos.getPassword()), Rol.USUARIO,
							EstadoUsuario.PENDIENTE));
			log.info("Solicitud de registro id={}", nuevo.getId());
			return new UsuarioResponse(nuevo.getUsername(), nuevo.getRol());
		} catch (DataIntegrityViolationException e) {
			// Dos registros con el mismo nombre a la vez: el segundo choca con el índice único.
			throw new UsuarioExistenteException();
		}
	}

	// Las solicitudes pendientes primero; dentro de cada grupo, por nombre.
	@Transactional(readOnly = true)
	public List<UsuarioAdminResponse> listar() {
		return repository.findAll().stream()
				.sorted(Comparator.comparing((Usuario u) -> u.getEstado() == EstadoUsuario.ACTIVO)
						.thenComparing(Usuario::getUsername))
				.map(UsuarioAdminResponse::de)
				.toList();
	}

	@Transactional
	public UsuarioAdminResponse aceptar(Long id, Rol rol) {
		Usuario usuario = buscar(id);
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
		repository.delete(usuario);
		log.info("Usuario id={} eliminado", id);
	}

	private Usuario buscar(Long id) {
		return repository.findById(id).orElseThrow(() -> new UsuarioNoEncontradoException(id));
	}

	private static boolean esElMismo(Usuario usuario, String username) {
		return usuario.getUsername().equals(username);
	}

}
