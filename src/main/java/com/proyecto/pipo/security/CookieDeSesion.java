package com.proyecto.pipo.security;

import java.time.Duration;
import java.util.Arrays;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;

// La cookie que lleva el JWT: cómo se arma, cómo se borra y cómo se lee.
@Component
public class CookieDeSesion {

	private final String nombre;
	// En producción debe ser true (la cookie solo viaja por HTTPS).
	private final boolean segura;

	public CookieDeSesion(@Value("${pipo.jwt.cookie-name:pipo_token}") String nombre,
			@Value("${pipo.jwt.cookie-secure:false}") boolean segura) {
		this.nombre = nombre;
		this.segura = segura;
	}

	public ResponseCookie crear(String token, Duration duracion) {
		return construir(token, duracion);
	}

	public ResponseCookie borrar() {
		return construir("", Duration.ZERO);
	}

	// El token de la petición, si trae la cookie y no está vacía.
	public Optional<String> leer(HttpServletRequest request) {
		Cookie[] cookies = request.getCookies();
		if (cookies == null) {
			return Optional.empty();
		}
		return Arrays.stream(cookies)
				.filter(cookie -> nombre.equals(cookie.getName()))
				.map(Cookie::getValue)
				.filter(valor -> !valor.isBlank())
				.findFirst();
	}

	// HttpOnly: el JavaScript no la lee. SameSite=Strict: el navegador no la manda desde otros sitios.
	private ResponseCookie construir(String valor, Duration duracion) {
		return ResponseCookie.from(nombre, valor)
				.httpOnly(true)
				.secure(segura)
				.sameSite("Strict")
				.path("/")
				.maxAge(duracion)
				.build();
	}

}
