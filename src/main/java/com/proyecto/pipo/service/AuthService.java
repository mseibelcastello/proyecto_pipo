package com.proyecto.pipo.service;

import java.time.Clock;
import java.time.Duration;
import java.util.Locale;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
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

	// Límites por defecto: 5 fallos seguidos de un mismo usuario, o 20 de una misma dirección, en 15 minutos.
	static final int MAX_FALLOS_USUARIO = 5;
	static final int MAX_FALLOS_IP = 20;
	static final Duration VENTANA = Duration.ofMinutes(15);

	private final UsuarioRepository repository;
	private final PasswordEncoder passwordEncoder;
	private final JwtService jwtService;
	// Hash de relleno: si el usuario no existe se compara igual, para que tarde lo mismo que
	// cuando existe y no se pueda averiguar qué usuarios hay midiendo el tiempo de respuesta.
	private final String hashFalso;

	// Fallos recientes por usuario y por dirección IP. Con los dos límites juntos: el de usuario frena a quien
	// prueba muchas contraseñas contra una cuenta, y el de IP a quien prueba una contraseña contra muchas cuentas
	// (que el de usuario solo no ve, porque cada cuenta recibe un solo intento).
	// El de IP solo funciona si se conoce la IP real de quien llama, y detrás del front (Next) no se conoce salvo que
	// haya un proxy inverso que la agregue (ver application.properties): por eso viene apagado (limitePorIp = false).
	private final VentanaDeFallos fallosPorUsuario;
	private final VentanaDeFallos fallosPorIp;
	private final boolean limitePorIp;

	public AuthService(UsuarioRepository repository, PasswordEncoder passwordEncoder, JwtService jwtService) {
		this(repository, passwordEncoder, jwtService, MAX_FALLOS_USUARIO, MAX_FALLOS_IP, false, VENTANA,
				Clock.systemUTC());
	}

	@Autowired
	public AuthService(UsuarioRepository repository, PasswordEncoder passwordEncoder, JwtService jwtService,
			@Value("${pipo.login.max-fallos-usuario:5}") int maxFallosUsuario,
			@Value("${pipo.login.max-fallos-ip:20}") int maxFallosIp,
			@Value("${pipo.login.limite-por-ip:false}") boolean limitePorIp,
			@Value("${pipo.login.ventana:15m}") Duration ventana) {
		this(repository, passwordEncoder, jwtService, maxFallosUsuario, maxFallosIp, limitePorIp, ventana,
				Clock.systemUTC());
	}

	AuthService(UsuarioRepository repository, PasswordEncoder passwordEncoder, JwtService jwtService,
			int maxFallosUsuario, int maxFallosIp, boolean limitePorIp, Duration ventana, Clock reloj) {
		this.repository = repository;
		this.passwordEncoder = passwordEncoder;
		this.jwtService = jwtService;
		this.hashFalso = passwordEncoder.encode("relleno-para-igualar-tiempos");
		this.fallosPorUsuario = new VentanaDeFallos(maxFallosUsuario, ventana, reloj);
		this.fallosPorIp = new VentanaDeFallos(maxFallosIp, ventana, reloj);
		this.limitePorIp = limitePorIp;
	}

	// ip: la dirección de quien intenta entrar (ver AuthController). Solo se usa si el límite por IP está activado.
	public Sesion login(LoginRequest datos, String ip) {
		String username = normalizar(datos.getUsername());
		long espera = Math.max(limitePorIp ? fallosPorIp.segundosDeBloqueo(ip) : 0,
				fallosPorUsuario.segundosDeBloqueo(username));
		if (espera > 0) {
			log.warn("Login bloqueado por demasiados intentos fallidos (ip={})", ip);
			throw new DemasiadosIntentosException(espera);
		}

		Optional<Usuario> usuario = repository.findByUsername(username);
		String hash = usuario.map(Usuario::getPasswordHash).orElse(hashFalso);
		boolean coincide = passwordEncoder.matches(datos.getPassword(), hash);
		if (usuario.isEmpty() || !coincide) {
			fallosPorUsuario.registrar(username);
			if (limitePorIp) {
				fallosPorIp.registrar(ip);
			}
			log.warn("Login fallido (ip={})", ip);
			throw new CredencialesInvalidasException();
		}

		// Solo se perdona al usuario: si se perdonara también a la dirección, quien tiene una cuenta propia podría
		// "limpiar" su contador entrando con ella entre un intento y otro.
		fallosPorUsuario.limpiar(username);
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

}
