package com.proyecto.pipo.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.proyecto.pipo.exception.TokenInvalidoException;
import com.proyecto.pipo.mail.NotificadorCuenta;
import com.proyecto.pipo.mail.SegundoPlano;
import com.proyecto.pipo.model.EstadoUsuario;
import com.proyecto.pipo.model.TipoToken;
import com.proyecto.pipo.model.Usuario;
import com.proyecto.pipo.repository.TokenUsuarioRepository;
import com.proyecto.pipo.repository.UsuarioRepository;

import lombok.extern.slf4j.Slf4j;

// Lo que se hace con los links que llegan por mail: confirmar el mail, cambiar la contraseña y recordar el usuario.
// Los pedidos de recuperación responden siempre lo mismo y mandan el mail en segundo plano: así no se puede
// averiguar qué mails están registrados ni por la respuesta ni por lo que tarda.
@Slf4j
@Service
public class CuentaService {

	private final UsuarioRepository repository;
	private final TokenUsuarioRepository tokensRepository;
	private final TokenUsuarioService tokens;
	private final PasswordEncoder passwordEncoder;
	private final NotificadorCuenta notificador;
	private final LimiteEnvios limite;
	private final SegundoPlano segundoPlano;

	public CuentaService(UsuarioRepository repository, TokenUsuarioRepository tokensRepository,
			TokenUsuarioService tokens, PasswordEncoder passwordEncoder, NotificadorCuenta notificador, LimiteEnvios limite,
			SegundoPlano segundoPlano) {
		this.repository = repository;
		this.tokensRepository = tokensRepository;
		this.tokens = tokens;
		this.passwordEncoder = passwordEncoder;
		this.notificador = notificador;
		this.limite = limite;
		this.segundoPlano = segundoPlano;
	}

	// Confirma el mail: la cuenta pasa a PENDIENTE y recién ahí le aparece la solicitud al administrador.
	@Transactional
	public void verificarMail(String codigo) {
		Usuario usuario = tokens.consumir(codigo, TipoToken.VERIFICACION);
		if (usuario.getEstado() == EstadoUsuario.SIN_VERIFICAR) {
			usuario.setEstado(EstadoUsuario.PENDIENTE);
			repository.save(usuario);
			log.info("Mail confirmado id={}, queda pendiente de un administrador", usuario.getId());
		}
	}

	// Manda el link para elegir una contraseña nueva, si hay una cuenta confirmada con ese mail.
	// Si la cola de mails está llena el pedido se descarta: responder distinto delataría qué mails existen.
	public void olvideLaClave(String email) {
		String mail = AuthService.normalizar(email);
		segundoPlano.ejecutar(() -> repository.findByEmail(mail)
				.filter(usuario -> usuario.getEstado() != EstadoUsuario.SIN_VERIFICAR)
				.filter(usuario -> limite.permitir(mail))
				.ifPresent(usuario -> {
					String codigo = tokens.crear(usuario, TipoToken.RECUPERACION);
					notificador.enviarRecuperacion(mail, usuario.getUsername(), codigo);
					log.info("Link de recuperación enviado id={}", usuario.getId());
				}));
	}

	// Manda el nombre de usuario, si hay una cuenta confirmada con ese mail.
	public void olvideElUsuario(String email) {
		String mail = AuthService.normalizar(email);
		segundoPlano.ejecutar(() -> repository.findByEmail(mail)
				.filter(usuario -> usuario.getEstado() != EstadoUsuario.SIN_VERIFICAR)
				.filter(usuario -> limite.permitir(mail))
				.ifPresent(usuario -> {
					notificador.enviarUsuario(mail, usuario.getUsername());
					log.info("Recordatorio de usuario enviado id={}", usuario.getId());
				}));
	}

	// Cambia la contraseña con el link del mail. Gasta el link y cualquier otro que hubiera pendiente, y cierra las sesiones abiertas.
	@Transactional
	public void restablecerClave(String codigo, String nuevaClave) {
		Usuario usuario = tokens.consumir(codigo, TipoToken.RECUPERACION);
		if (usuario.getEstado() == EstadoUsuario.SIN_VERIFICAR) {
			throw new TokenInvalidoException();
		}
		usuario.setPasswordHash(passwordEncoder.encode(nuevaClave));
		usuario.cerrarSesiones();
		repository.save(usuario);
		tokensRepository.deleteByUsuarioId(usuario.getId());
		log.info("Contraseña cambiada por recuperación id={}", usuario.getId());
	}

}
