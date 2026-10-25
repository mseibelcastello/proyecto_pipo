package com.proyecto.pipo.controller;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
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

import com.proyecto.pipo.dto.LoginRequest;
import com.proyecto.pipo.dto.RegistroRequest;
import com.proyecto.pipo.dto.UsuarioResponse;
import com.proyecto.pipo.exception.CredencialesInvalidasException;
import com.proyecto.pipo.security.JwtService;
import com.proyecto.pipo.service.AuthService;
import com.proyecto.pipo.service.UsuarioService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

	private final AuthService authService;
	private final UsuarioService usuarioService;
	private final JwtService jwtService;

	@Value("${pipo.jwt.cookie-name:pipo_token}")
	private String nombreCookie;

	// En producción debe ser true (la cookie solo viaja por HTTPS).
	@Value("${pipo.jwt.cookie-secure:false}")
	private boolean cookieSegura;

	@PostMapping("/login")
	public ResponseEntity<UsuarioResponse> login(@Valid @RequestBody LoginRequest datos) {
		AuthService.Sesion sesion = authService.login(datos);
		return ResponseEntity.ok()
				.header(HttpHeaders.SET_COOKIE, cookie(sesion.token(), jwtService.duracion()).toString())
				.body(sesion.usuario());
	}

	// Pública: cualquiera puede pedir una cuenta. Queda pendiente hasta que un administrador la acepta.
	@PostMapping("/registro")
	@ResponseStatus(HttpStatus.CREATED)
	public UsuarioResponse registro(@Valid @RequestBody RegistroRequest datos) {
		return usuarioService.registrar(datos);
	}

	@PostMapping("/logout")
	public ResponseEntity<Void> logout() {
		return ResponseEntity.noContent()
				.header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO).toString())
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

	// HttpOnly: el JavaScript no la lee. SameSite=Strict: el navegador no la manda desde otros sitios.
	private ResponseCookie cookie(String valor, Duration duracion) {
		return ResponseCookie.from(nombreCookie, valor)
				.httpOnly(true)
				.secure(cookieSegura)
				.sameSite("Strict")
				.path("/")
				.maxAge(duracion)
				.build();
	}

}
