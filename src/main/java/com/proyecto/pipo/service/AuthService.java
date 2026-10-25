package com.proyecto.pipo.service;

import java.util.Locale;
import java.util.Optional;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.proyecto.pipo.dto.LoginRequest;
import com.proyecto.pipo.dto.UsuarioResponse;
import com.proyecto.pipo.exception.CredencialesInvalidasException;
import com.proyecto.pipo.exception.CuentaPendienteException;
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

	private final UsuarioRepository repository;
	private final PasswordEncoder passwordEncoder;
	private final JwtService jwtService;
	private final LimitadorDeLogin limitador;
	// Hash de relleno: si el usuario no existe se compara igual, para que tarde lo mismo que
	// cuando existe y no se pueda averiguar qué usuarios hay midiendo el tiempo de respuesta.
	private final String hashFalso;

	public AuthService(UsuarioRepository repository, PasswordEncoder passwordEncoder, JwtService jwtService,
			LimitadorDeLogin limitador) {
		this.repository = repository;
		this.passwordEncoder = passwordEncoder;
		this.jwtService = jwtService;
		this.limitador = limitador;
		this.hashFalso = passwordEncoder.encode("relleno-para-igualar-tiempos");
	}

	// ip: la dirección de quien intenta entrar (ver AuthController). Solo se usa si el límite por IP está activado.
	public Sesion login(LoginRequest datos, String ip) {
		String username = normalizar(datos.getUsername());
		limitador.verificar(username, ip);

		Optional<Usuario> usuario = repository.findByUsername(username);
		String hash = usuario.map(Usuario::getPasswordHash).orElse(hashFalso);
		boolean coincide = passwordEncoder.matches(datos.getPassword(), hash);
		if (usuario.isEmpty() || !coincide) {
			limitador.registrarFallo(username, ip);
			log.warn("Login fallido (ip={})", ip);
			throw new CredencialesInvalidasException();
		}

		limitador.perdonar(username);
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

	// Cierra las sesiones del usuario, pero solo si el token que lo pide es de la sesión vigente (ver
	// UsuarioRepository.cerrarSesiones).
	@Transactional
	public void cerrarSesiones(String username, int version) {
		if (repository.cerrarSesiones(username, version) > 0) {
			log.info("Sesiones cerradas por logout");
		}
	}

	public static String normalizar(String username) {
		return username.trim().toLowerCase(Locale.ROOT);
	}

}
