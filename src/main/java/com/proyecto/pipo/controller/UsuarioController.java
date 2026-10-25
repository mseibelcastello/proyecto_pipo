package com.proyecto.pipo.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.proyecto.pipo.dto.CambioRolRequest;
import com.proyecto.pipo.dto.UsuarioAdminResponse;
import com.proyecto.pipo.exception.CredencialesInvalidasException;
import com.proyecto.pipo.service.UsuarioAdminService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// Solo para ADMIN: SecurityConfig exige el rol en todo /api/usuarios.
@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
public class UsuarioController {

	private final UsuarioAdminService service;

	@GetMapping
	public List<UsuarioAdminResponse> listar() {
		return service.listar();
	}

	// Acepta una solicitud pendiente y le da el rol indicado.
	@PostMapping("/{id}/aceptar")
	public UsuarioAdminResponse aceptar(@PathVariable Long id, @Valid @RequestBody CambioRolRequest datos) {
		return service.aceptar(id, datos.getRol());
	}

	@PutMapping("/{id}/rol")
	public UsuarioAdminResponse cambiarRol(@PathVariable Long id, @Valid @RequestBody CambioRolRequest datos,
			@AuthenticationPrincipal Jwt jwt) {
		return service.cambiarRol(id, datos.getRol(), quien(jwt));
	}

	// Elimina un usuario o rechaza una solicitud pendiente.
	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void eliminar(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
		service.eliminar(id, quien(jwt));
	}

	private static String quien(Jwt jwt) {
		if (jwt == null) {
			throw new CredencialesInvalidasException();
		}
		return jwt.getSubject();
	}

}
