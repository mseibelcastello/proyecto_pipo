package com.proyecto.pipo.controller;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.proyecto.pipo.dto.EmailRequest;
import com.proyecto.pipo.dto.LoginRequest;
import com.proyecto.pipo.dto.RegistroRequest;
import com.proyecto.pipo.dto.RestablecerClaveRequest;
import com.proyecto.pipo.dto.TokenRequest;
import com.proyecto.pipo.dto.UsuarioResponse;
import com.proyecto.pipo.exception.CredencialesInvalidasException;
import com.proyecto.pipo.security.CookieDeSesion;
import com.proyecto.pipo.security.JwtService;
import com.proyecto.pipo.service.AuthService;
import com.proyecto.pipo.service.CuentaService;
import com.proyecto.pipo.service.RegistroService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

	private final AuthService authService;
	private final RegistroService registroService;
	private final CuentaService cuentaService;
	private final JwtService jwtService;
	private final CookieDeSesion cookie;

	@PostMapping("/login")
	public ResponseEntity<UsuarioResponse> login(@Valid @RequestBody LoginRequest datos, HttpServletRequest request) {
		// getRemoteAddr(): con el front adelante, Tomcat ya puso acá la dirección real de quien llama (ver
		// server.forward-headers-strategy en application.properties), no la del front.
		AuthService.Sesion sesion = authService.login(datos, request.getRemoteAddr());
		return ResponseEntity.ok()
				.header(HttpHeaders.SET_COOKIE, cookie.crear(sesion.token(), jwtService.duracion()).toString())
				.body(sesion.usuario());
	}

	// Pública: cualquiera puede pedir una cuenta. Primero tiene que confirmar el mail y después queda pendiente
	// hasta que un administrador la acepta.
	@PostMapping("/registro")
	@ResponseStatus(HttpStatus.CREATED)
	public UsuarioResponse registro(@Valid @RequestBody RegistroRequest datos) {
		return registroService.registrar(datos);
	}

	// El link del mail de verificación.
	@PostMapping("/verificar-mail")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void verificarMail(@Valid @RequestBody TokenRequest datos) {
		cuentaService.verificarMail(datos.getToken());
	}

	// Los pedidos de recuperación responden 202 exista o no el mail (ver CuentaService).
	@PostMapping("/olvide-clave")
	@ResponseStatus(HttpStatus.ACCEPTED)
	public void olvideLaClave(@Valid @RequestBody EmailRequest datos) {
		cuentaService.olvideLaClave(datos.getEmail());
	}

	@PostMapping("/olvide-usuario")
	@ResponseStatus(HttpStatus.ACCEPTED)
	public void olvideElUsuario(@Valid @RequestBody EmailRequest datos) {
		cuentaService.olvideElUsuario(datos.getEmail());
	}

	@PostMapping("/restablecer-clave")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void restablecerClave(@Valid @RequestBody RestablecerClaveRequest datos) {
		cuentaService.restablecerClave(datos.getToken(), datos.getPassword());
	}

	@PostMapping("/logout")
	public ResponseEntity<Void> logout(HttpServletRequest request) {
		// La ruta es pública (el filtro no mira la cookie, para que cerrar sesión funcione aunque el token esté
		// vencido), así que el token se lee acá. Si no es válido solo se borra la cookie.
		cookie.leer(request).flatMap(jwtService::identificar)
				.ifPresent(sesion -> authService.cerrarSesiones(sesion.username(), sesion.version()));
		return ResponseEntity.noContent()
				.header(HttpHeaders.SET_COOKIE, cookie.borrar().toString())
				.build();
	}

	// El front lo usa para saber quién está logueado (no puede leer la cookie HttpOnly).
	@GetMapping("/me")
	public UsuarioResponse yo(@AuthenticationPrincipal Jwt jwt) {
		if (jwt == null) {
			throw new CredencialesInvalidasException();
		}
		return authService.yo(jwt.getSubject());
	}

}
