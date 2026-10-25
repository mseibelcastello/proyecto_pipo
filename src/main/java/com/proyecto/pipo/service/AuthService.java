package com.proyecto.pipo.service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.proyecto.pipo.dto.LoginRequest;
import com.proyecto.pipo.dto.UsuarioResponse;
import com.proyecto.pipo.exception.CredencialesInvalidasException;
import com.proyecto.pipo.exception.CuentaPendienteException;
import com.proyecto.pipo.exception.DemasiadosIntentosException;
import com.proyecto.pipo.exception.MailSinVerificarException;
import com.proyecto.pipo.model.EstadoUsuario;
import com.proyecto.pipo.model.Usuario;
import com.proyecto.pipo.repository.UsuarioRepository;
import com.proyecto.pipo.security.JwtService;

import lombok.extern.slf4j.Slf4j;

// Los logs no incluyen el usuario que se intentó usar (lo escribe quien ataca): solo ids.
@Slf4j
@Service
public class AuthService {

	public record Sesion(String token, UsuarioResponse usuario) {
	}

	private static final int MAX_FALLOS = 5;
	private static final Duration VENTANA = Duration.ofMinutes(15);
	private static final int MAX_USUARIOS_RECORDADOS = 10_000;

	private final UsuarioRepository repository;
	private final PasswordEncoder passwordEncoder;
	private final JwtService jwtService;
	// Hash de relleno: si el usuario no existe se compara igual, para que tarde lo mismo que
	// cuando existe y no se pueda averiguar qué usuarios hay midiendo el tiempo de respuesta.
	private final String hashFalso;

	// Fallos recientes por usuario, en memoria (se pierden al reiniciar). Acotado para que enviar
	// miles de usuarios inventados no llene la memoria.
	private final Map<String, Deque<Instant>> fallos = new LinkedHashMap<>(16, 0.75f, true) {
		@Override
		protected boolean removeEldestEntry(Map.Entry<String, Deque<Instant>> eldest) {
			return size() > MAX_USUARIOS_RECORDADOS;
		}
	};

	public AuthService(UsuarioRepository repository, PasswordEncoder passwordEncoder, JwtService jwtService) {
		this.repository = repository;
		this.passwordEncoder = passwordEncoder;
		this.jwtService = jwtService;
		this.hashFalso = passwordEncoder.encode("relleno-para-igualar-tiempos");
	}

	public Sesion login(LoginRequest datos) {
		String username = normalizar(datos.getUsername());
		if (bloqueado(username)) {
			log.warn("Login bloqueado: demasiados intentos fallidos");
			throw new DemasiadosIntentosException();
		}

		Optional<Usuario> usuario = repository.findByUsername(username);
		String hash = usuario.map(Usuario::getPasswordHash).orElse(hashFalso);
		boolean coincide = passwordEncoder.matches(datos.getPassword(), hash);
		if (usuario.isEmpty() || !coincide) {
			registrarFallo(username);
			log.warn("Login fallido");
			throw new CredencialesInvalidasException();
		}

		limpiarFallos(username);
		Usuario encontrado = usuario.get();
		// Recién acá, con la contraseña ya comprobada, se avisa qué le falta a la cuenta.
		if (encontrado.getEstado() == EstadoUsuario.SIN_VERIFICAR) {
			throw new MailSinVerificarException();
		}
		if (encontrado.getEstado() != EstadoUsuario.ACTIVO) {
			log.info("Login de una cuenta pendiente id={}", encontrado.getId());
			throw new CuentaPendienteException();
		}
		log.info("Login correcto id={} rol={}", encontrado.getId(), encontrado.getRol());
		return new Sesion(jwtService.crear(encontrado), new UsuarioResponse(encontrado.getUsername(), encontrado.getRol()));
	}

	// Quién es un usuario con sesión, según la base (no según el token: el rol pudo cambiar después).
	public UsuarioResponse yo(String username) {
		return repository.findByUsername(username)
				.filter(usuario -> usuario.getEstado() == EstadoUsuario.ACTIVO)
				.map(usuario -> new UsuarioResponse(usuario.getUsername(), usuario.getRol()))
				.orElseThrow(CredencialesInvalidasException::new);
	}

	public static String normalizar(String username) {
		return username.trim().toLowerCase(Locale.ROOT);
	}

	private synchronized boolean bloqueado(String username) {
		Deque<Instant> recientes = fallos.get(username);
		if (recientes == null) {
			return false;
		}
		descartarViejos(recientes);
		return recientes.size() >= MAX_FALLOS;
	}

	private synchronized void registrarFallo(String username) {
		Deque<Instant> recientes = fallos.computeIfAbsent(username, clave -> new ArrayDeque<>());
		descartarViejos(recientes);
		recientes.addLast(Instant.now());
	}

	private synchronized void limpiarFallos(String username) {
		fallos.remove(username);
	}

	private static void descartarViejos(Deque<Instant> recientes) {
		Instant limite = Instant.now().minus(VENTANA);
		while (!recientes.isEmpty() && recientes.peekFirst().isBefore(limite)) {
			recientes.removeFirst();
		}
	}

}
