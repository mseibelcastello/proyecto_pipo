package com.proyecto.pipo.security;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;

import com.proyecto.pipo.model.EstadoUsuario;
import com.proyecto.pipo.model.Usuario;
import com.proyecto.pipo.repository.UsuarioRepository;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;

// El JWT viaja en una cookie HttpOnly (el JavaScript del navegador no puede leerla).
// La API no guarda sesión en el servidor: cada petición se autentica con el token de la cookie.
@Configuration
public class SecurityConfig {

	@Bean
	PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	@Bean
	JwtDecoder jwtDecoder(JwtService jwtService) {
		return jwtService.decoder();
	}

	@Bean
	@Profile("!test")
	SecurityFilterChain filtros(HttpSecurity http, @Value("${pipo.jwt.cookie-name:pipo_token}") String nombreCookie,
			UsuarioRepository usuarios) throws Exception {
		AuthenticationEntryPoint noAutenticado = (request, response, ex) -> responderError(response,
				HttpServletResponse.SC_UNAUTHORIZED, "No autenticado");
		AccessDeniedHandler sinPermiso = (request, response, ex) -> responderError(response,
				HttpServletResponse.SC_FORBIDDEN, "No tenés permiso para hacer esto");

		http
				// CSRF desactivado a propósito: la cookie es SameSite=Strict (el navegador no la manda
				// desde otros sitios) y la API solo acepta JSON, que un formulario ajeno no puede enviar.
				.csrf(AbstractHttpConfigurer::disable)
				.cors(Customizer.withDefaults())
				// La API solo devuelve JSON: no necesita cargar nada. Con esta política, si algún día una respuesta
				// se interpretara como página, el navegador no ejecutaría ni cargaría nada de ella.
				.headers(cabeceras -> cabeceras.contentSecurityPolicy(
						csp -> csp.policyDirectives("default-src 'none'; frame-ancestors 'none'")))
				.sessionManagement(sesion -> sesion.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.authorizeHttpRequests(reglas -> reglas
						.requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
						// Cualquiera puede pedir una cuenta; queda pendiente hasta que un administrador la acepta.
						.requestMatchers(HttpMethod.POST, "/api/auth/registro", "/api/auth/verificar-mail",
								"/api/auth/olvide-clave", "/api/auth/olvide-usuario", "/api/auth/restablecer-clave")
						.permitAll()
						// Cerrar sesión no necesita estar autenticado: con un token vencido también hay que
						// poder borrar la cookie.
						.requestMatchers(HttpMethod.POST, "/api/auth/logout").permitAll()
						.requestMatchers("/api/usuarios/**").hasRole("ADMIN")
						.anyRequest().authenticated())
				.exceptionHandling(errores -> errores
						.authenticationEntryPoint(noAutenticado)
						.accessDeniedHandler(sinPermiso))
				.oauth2ResourceServer(recurso -> recurso
						.bearerTokenResolver(resolverDesdeCookie(nombreCookie))
						.authenticationEntryPoint(noAutenticado)
						.accessDeniedHandler(sinPermiso)
						.jwt(jwt -> jwt.jwtAuthenticationConverter(convertidor(usuarios))));
		return http.build();
	}

	// Perfil "test": los tests existentes no se autentican, así que la API queda abierta.
	// Quien escriba tests de seguridad debe quitar este perfil de la cadena abierta.
	@Bean
	@Profile("test")
	SecurityFilterChain filtrosAbiertos(HttpSecurity http) throws Exception {
		http.csrf(AbstractHttpConfigurer::disable)
				.authorizeHttpRequests(reglas -> reglas.anyRequest().permitAll());
		return http.build();
	}

	// Rutas públicas que no deben mirar la cookie: si el navegador trae una vencida o inválida (la sesión
	// venció, o el backend se reinició con otra clave), el filtro la rechazaría con 401 antes de llegar a la
	// ruta, y el usuario no podría iniciar sesión de nuevo ni cerrarla.
	private static final Set<String> RUTAS_QUE_IGNORAN_LA_COOKIE = Set.of("/api/auth/login", "/api/auth/registro", "/api/auth/verificar-mail",
			"/api/auth/olvide-clave", "/api/auth/olvide-usuario", "/api/auth/restablecer-clave", "/api/auth/logout");

	// Lee el token de la cookie en vez del header Authorization.
	private static BearerTokenResolver resolverDesdeCookie(String nombreCookie) {
		return request -> {
			if (RUTAS_QUE_IGNORAN_LA_COOKIE.contains(request.getRequestURI())) {
				return null;
			}
			Cookie[] cookies = request.getCookies();
			if (cookies == null) {
				return null;
			}
			return Arrays.stream(cookies)
					.filter(cookie -> nombreCookie.equals(cookie.getName()))
					.map(Cookie::getValue)
					.filter(valor -> !valor.isBlank())
					.findFirst()
					.orElse(null);
		};
	}

	// El rol y el acceso salen de la base en cada petición, no del token (que dura horas): así, si un
	// administrador cambia el rol de alguien o lo elimina, el cambio vale enseguida.
	private static Converter<Jwt, AbstractAuthenticationToken> convertidor(UsuarioRepository usuarios) {
		return jwt -> {
			Usuario usuario = usuarios.findByUsername(jwt.getSubject())
					.filter(u -> u.getEstado() == EstadoUsuario.ACTIVO)
					.orElseThrow(() -> new InvalidBearerTokenException("El usuario ya no tiene acceso"));
			return new JwtAuthenticationToken(jwt, List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getRol().name())),
					usuario.getUsername());
		};
	}

	private static void responderError(HttpServletResponse response, int estado, String mensaje) throws IOException {
		response.setStatus(estado);
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		response.setCharacterEncoding(StandardCharsets.UTF_8.name());
		response.getWriter().write("{\"general\":\"" + mensaje + "\"}");
	}

}
