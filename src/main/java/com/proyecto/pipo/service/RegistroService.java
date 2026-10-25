package com.proyecto.pipo.service;

import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.proyecto.pipo.dto.RegistroRequest;
import com.proyecto.pipo.dto.UsuarioResponse;
import com.proyecto.pipo.exception.DemasiadasSolicitudesException;
import com.proyecto.pipo.exception.DemasiadosEnviosException;
import com.proyecto.pipo.exception.EmailExistenteException;
import com.proyecto.pipo.exception.UsuarioExistenteException;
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

import lombok.extern.slf4j.Slf4j;

// Registro de usuarios nuevos. Tiene dos pasos: la cuenta queda SIN_VERIFICAR hasta que la persona confirma su mail
// (ver CuentaService) y recién entonces pasa a PENDIENTE, que es lo que ve el administrador.
// Los logs llevan ids y no nombres de usuario ni mails (los escribe quien se registra).
@Slf4j
@Service
public class RegistroService {

	// Cualquiera puede registrarse, así que se limita cuántas cuentas pueden esperar: las que esperan la
	// respuesta de un administrador y las que todavía no confirmaron el mail. Evita llenar la base de cuentas.
	static final int MAX_PENDIENTES = 50;
	static final int MAX_SIN_VERIFICAR = 200;

	private final UsuarioRepository repository;
	private final TokenUsuarioRepository tokensRepository;
	private final TokenUsuarioService tokens;
	private final PasswordEncoder passwordEncoder;
	private final NotificadorCuenta notificador;
	private final LimiteEnvios limite;
	private final SegundoPlano segundoPlano;
	private final TransactionTemplate transaccion;

	public RegistroService(UsuarioRepository repository, TokenUsuarioRepository tokensRepository,
			TokenUsuarioService tokens, PasswordEncoder passwordEncoder, NotificadorCuenta notificador,
			LimiteEnvios limite, SegundoPlano segundoPlano, PlatformTransactionManager transacciones) {
		this.repository = repository;
		this.tokensRepository = tokensRepository;
		this.tokens = tokens;
		this.passwordEncoder = passwordEncoder;
		this.notificador = notificador;
		this.limite = limite;
		this.segundoPlano = segundoPlano;
		this.transaccion = new TransactionTemplate(transacciones);
	}

	// La cuenta nueva siempre entra como USUARIO sin verificar: el rol lo decide el administrador al aceptarla.
	// El mail de verificación sale en segundo plano, para que un SMTP caído no cuelgue la petición. Si la cola de
	// mails está llena no queda nada guardado y se responde 503. Si el envío falla después, la cuenta se descarta
	// (no ocupa cupo) y quien se registró puede volver a pedirla.
	// Un nombre o un mail de una cuenta que nunca se verificó se puede volver a pedir (así quien no recibió el
	// mail puede registrarse de nuevo, y nadie se queda con un nombre sin haber confirmado nada).
	public UsuarioResponse registrar(RegistroRequest datos) {
		String username = AuthService.normalizar(datos.getUsername());
		String email = AuthService.normalizar(datos.getEmail());

		limpiarVencidas();
		Usuario conEseNombre = repository.findByUsername(username).orElse(null);
		Usuario conEseMail = repository.findByEmail(email).orElse(null);
		verificarDisponibles(conEseNombre, conEseMail);
		verificarCupo();
		if (!limite.permitir(email)) {
			throw new DemasiadosEnviosException();
		}

		// La cuota del mail ya está tomada: si el mail no llega a la cola, se devuelve.
		String hash = passwordEncoder.encode(datos.getPassword());
		Creada creada;
		try {
			creada = transaccion.execute(estado -> {
				Stream.of(conEseNombre, conEseMail).filter(Objects::nonNull).distinct().forEach(this::borrarCompleto);
				repository.flush();
				Usuario nuevo = repository.saveAndFlush(
						new Usuario(null, username, hash, email, Rol.USUARIO, EstadoUsuario.SIN_VERIFICAR));
				return new Creada(nuevo.getId(), tokens.crear(nuevo, TipoToken.VERIFICACION));
			});
		} catch (DataIntegrityViolationException e) {
			limite.liberar(email);
			// Dos registros con el mismo nombre o mail a la vez: el segundo choca con el índice único.
			throw new UsuarioExistenteException();
		} catch (RuntimeException e) {
			limite.liberar(email);
			throw e;
		}

		boolean aceptado = segundoPlano.ejecutar(() -> enviarVerificacion(creada, username, email));
		if (!aceptado) {
			limite.liberar(email);
			descartarSiSigueSinVerificar(creada.id());
			throw new CorreoNoDisponibleException("La cola de mails está llena: se rechazó un registro");
		}
		log.info("Registro nuevo id={}, falta confirmar el mail", creada.id());
		return new UsuarioResponse(username, Rol.USUARIO);
	}

	private void enviarVerificacion(Creada creada, String username, String email) {
		try {
			notificador.enviarVerificacion(email, username, creada.codigo());
		} catch (RuntimeException e) {
			log.warn("No se pudo mandar el mail de verificación id={}: {}", creada.id(), e.getClass().getSimpleName());
			descartarSiSigueSinVerificar(creada.id());
		}
	}

	private void descartarSiSigueSinVerificar(Long id) {
		transaccion.executeWithoutResult(estado -> repository.findById(id)
				.filter(usuario -> usuario.getEstado() == EstadoUsuario.SIN_VERIFICAR)
				.ifPresent(this::borrarCompleto));
	}

	// Solo una cuenta sin verificar libera su nombre o su mail.
	private static void verificarDisponibles(Usuario conEseNombre, Usuario conEseMail) {
		if (conEseNombre != null && conEseNombre.getEstado() != EstadoUsuario.SIN_VERIFICAR) {
			throw new UsuarioExistenteException();
		}
		if (conEseMail != null && conEseMail.getEstado() != EstadoUsuario.SIN_VERIFICAR) {
			throw new EmailExistenteException();
		}
	}

	private void verificarCupo() {
		if (repository.countByEstado(EstadoUsuario.PENDIENTE) >= MAX_PENDIENTES
				|| repository.countByEstado(EstadoUsuario.SIN_VERIFICAR) >= MAX_SIN_VERIFICAR) {
			log.warn("Registro rechazado: hay demasiadas solicitudes sin responder");
			throw new DemasiadasSolicitudesException();
		}
	}

	private record Creada(Long id, String codigo) {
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

}
