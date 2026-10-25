package com.proyecto.pipo.service;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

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
import com.proyecto.pipo.model.EstadoUsuario;
import com.proyecto.pipo.model.Rol;
import com.proyecto.pipo.model.TipoToken;
import com.proyecto.pipo.model.TokenUsuario;
import com.proyecto.pipo.model.Usuario;
import com.proyecto.pipo.repository.TokenUsuarioRepository;
import com.proyecto.pipo.repository.UsuarioRepository;

import lombok.extern.slf4j.Slf4j;

// Registro de usuarios nuevos y administración: listar, aceptar, cambiar el rol, eliminar.
// El registro tiene dos pasos: la cuenta queda SIN_VERIFICAR hasta que la persona confirma su mail (ver
// CuentaService) y recién entonces pasa a PENDIENTE, que es lo que ve el administrador.
// Los logs llevan ids y no nombres de usuario ni mails (los escribe quien se registra).
@Slf4j
@Service
public class UsuarioService {

	// Cualquiera puede registrarse, así que se limita cuántas cuentas pueden esperar: las que esperan la
	// respuesta de un administrador y las que todavía no confirmaron el mail. Evita llenar la base de cuentas.
	static final int MAX_PENDIENTES = 50;
	static final int MAX_SIN_VERIFICAR = 200;

	private final UsuarioRepository repository;
	private final TokenUsuarioRepository tokensRepository;
	private final TokenUsuarioService tokens;
	private final PasswordEncoder passwordEncoder;
	private final Correo correo;
	private final LimiteEnvios limite;
	private final TransactionTemplate transaccion;
	private final String urlApp;

	public UsuarioService(UsuarioRepository repository, TokenUsuarioRepository tokensRepository,
			TokenUsuarioService tokens, PasswordEncoder passwordEncoder, Correo correo, LimiteEnvios limite,
			PlatformTransactionManager transacciones, @Value("${pipo.app.url:http://localhost:3000}") String urlApp) {
		this.repository = repository;
		this.tokensRepository = tokensRepository;
		this.tokens = tokens;
		this.passwordEncoder = passwordEncoder;
		this.correo = correo;
		this.limite = limite;
		this.transaccion = new TransactionTemplate(transacciones);
		this.urlApp = urlApp.endsWith("/") ? urlApp.substring(0, urlApp.length() - 1) : urlApp;
	}

	// La cuenta nueva siempre entra como USUARIO sin verificar: el rol lo decide el administrador al aceptarla.
	// Se manda el mail de verificación antes de terminar; si no se puede mandar, no queda nada guardado.
	// Un nombre o un mail de una cuenta que nunca se verificó se puede volver a pedir (así quien no recibió el
	// mail puede registrarse de nuevo, y nadie se queda con un nombre sin haber confirmado nada).
	public UsuarioResponse registrar(RegistroRequest datos) {
		String username = AuthService.normalizar(datos.getUsername());
		String email = normalizarEmail(datos.getEmail());

		limpiarVencidas();
		Usuario conEseNombre = repository.findByUsername(username).orElse(null);
		Usuario conEseMail = repository.findByEmail(email).orElse(null);
		if (conEseNombre != null && conEseNombre.getEstado() != EstadoUsuario.SIN_VERIFICAR) {
			throw new UsuarioExistenteException();
		}
		if (conEseMail != null && conEseMail.getEstado() != EstadoUsuario.SIN_VERIFICAR) {
			throw new EmailExistenteException();
		}
		if (repository.countByEstado(EstadoUsuario.PENDIENTE) >= MAX_PENDIENTES
				|| repository.countByEstado(EstadoUsuario.SIN_VERIFICAR) >= MAX_SIN_VERIFICAR) {
			log.warn("Registro rechazado: hay demasiadas solicitudes sin responder");
			throw new DemasiadasSolicitudesException();
		}
		if (!limite.permitir(email)) {
			throw new DemasiadosEnviosException();
		}

		String hash = passwordEncoder.encode(datos.getPassword());
		Creada creada;
		try {
			creada = transaccion.execute(estado -> {
				Stream.of(conEseNombre, conEseMail).filter(Objects::nonNull).distinct().forEach(this::borrarCompleto);
				repository.flush();
				Usuario nuevo = repository.saveAndFlush(
						new Usuario(null, username, hash, email, Rol.USUARIO, EstadoUsuario.SIN_VERIFICAR));
				return new Creada(nuevo, tokens.crear(nuevo, TipoToken.VERIFICACION));
			});
		} catch (DataIntegrityViolationException e) {
			// Dos registros con el mismo nombre o mail a la vez: el segundo choca con el índice único.
			throw new UsuarioExistenteException();
		}

		try {
			correo.enviar(email, "Confirmá tu mail en Pipo", """
					Hola %s,

					Para terminar de pedir tu cuenta en Pipo, confirmá tu mail entrando a este link (dura 24 horas):

					%s/verificar?token=%s

					Después de confirmarlo, un administrador va a revisar tu solicitud.

					Si no pediste esta cuenta, ignorá este mail.
					""".formatted(username, urlApp, creada.codigo()));
		} catch (RuntimeException e) {
			transaccion.executeWithoutResult(estado -> borrarCompleto(creada.usuario()));
			throw e;
		}
		log.info("Registro nuevo id={}, falta confirmar el mail", creada.usuario().getId());
		return new UsuarioResponse(username, Rol.USUARIO);
	}

	private record Creada(Usuario usuario, String codigo) {
	}

	// Las cuentas que nunca confirmaron el mail y cuyo link ya venció no tienen sentido: se borran.
	private void limpiarVencidas() {
		transaccion.executeWithoutResult(estado -> {
			List<TokenUsuario> vencidos = tokensRepository.findByTipoAndVenceEnBefore(TipoToken.VERIFICACION,
					System.currentTimeMillis());
			vencidos.stream().map(TokenUsuario::getUsuario)
					.filter(usuario -> usuario.getEstado() == EstadoUsuario.SIN_VERIFICAR)
					.forEach(this::borrarCompleto);
			tokensRepository.deleteAll(vencidos);
		});
	}

	private void borrarCompleto(Usuario usuario) {
		tokensRepository.deleteByUsuarioId(usuario.getId());
		repository.delete(usuario);
	}

	static String normalizarEmail(String email) {
		return AuthService.normalizar(email);
	}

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

	private Usuario buscar(Long id) {
		return repository.findById(id).orElseThrow(() -> new UsuarioNoEncontradoException(id));
	}

	private static boolean esElMismo(Usuario usuario, String username) {
		return usuario.getUsername().equals(username);
	}

}
