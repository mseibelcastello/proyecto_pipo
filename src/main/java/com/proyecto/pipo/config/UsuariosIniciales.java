package com.proyecto.pipo.config;

import java.security.SecureRandom;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.proyecto.pipo.model.EstadoUsuario;
import com.proyecto.pipo.model.Rol;
import com.proyecto.pipo.model.Usuario;
import com.proyecto.pipo.repository.UsuarioRepository;
import com.proyecto.pipo.service.AuthService;

import lombok.extern.slf4j.Slf4j;

// Crea el primer ADMIN si todavía no hay usuarios. Los demás se registran desde el login y un
// administrador los acepta.
@Slf4j
@Configuration
@Profile("!test")
public class UsuariosIniciales {

	// Mismos límites que RegistroRequest; 72 es el máximo que BCrypt usa de una contraseña.
	private static final int LARGO_MINIMO = 8;
	private static final int LARGO_MAXIMO = 72;
	private static final int LARGO_GENERADA = 16;
	// Sin caracteres que se confunden al leerlos (0/O, 1/l/I).
	private static final String CARACTERES = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789";

	@Bean
	CommandLineRunner crearAdminInicial(UsuarioRepository repository, PasswordEncoder passwordEncoder,
			Environment entorno,
			@Value("${pipo.admin.username:admin}") String username,
			@Value("${pipo.admin.password:}") String password,
			@Value("${pipo.admin.email:}") String email) {
		return args -> {
			if (repository.count() > 0) {
				return;
			}

			String contrasenia = password;
			boolean generada = false;
			if (contrasenia.isBlank()) {
				if (!entorno.acceptsProfiles(Profiles.of("dev"))) {
					log.error("No hay usuarios y falta PIPO_ADMIN_PASSWORD: nadie va a poder iniciar sesión");
					return;
				}
				contrasenia = generarContrasenia();
				generada = true;
			}
			if (contrasenia.length() < LARGO_MINIMO || contrasenia.length() > LARGO_MAXIMO) {
				// Solo el largo, nunca la contraseña. Corta el arranque a propósito: mejor eso que un admin débil.
				throw new IllegalStateException("La contraseña del admin (PIPO_ADMIN_PASSWORD en el archivo .env) tiene "
						+ contrasenia.length() + " caracteres y debe tener entre " + LARGO_MINIMO + " y " + LARGO_MAXIMO + ". Cambiala y volvé a arrancar");
			}

			String nombre = AuthService.normalizar(username);
			String mail = email.isBlank() ? null : AuthService.normalizar(email);
			repository.save(new Usuario(null, nombre, passwordEncoder.encode(contrasenia), mail, Rol.ADMIN,
					EstadoUsuario.ACTIVO));
			if (generada) {
				// Única vez que se muestra: en dev, para poder entrar la primera vez.
				log.warn("Usuario inicial creado -> usuario: {}  contraseña: {}", nombre, contrasenia);
			} else {
				log.info("Usuario inicial '{}' creado con rol ADMIN", nombre);
			}
		};
	}

	private static String generarContrasenia() {
		SecureRandom azar = new SecureRandom();
		StringBuilder contrasenia = new StringBuilder();
		for (int i = 0; i < LARGO_GENERADA; i++) {
			contrasenia.append(CARACTERES.charAt(azar.nextInt(CARACTERES.length())));
		}
		return contrasenia.toString();
	}

}
