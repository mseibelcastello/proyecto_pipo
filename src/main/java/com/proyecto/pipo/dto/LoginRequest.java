package com.proyecto.pipo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.ToString;

@Data
// La contraseña nunca debe aparecer en un log ni en un toString.
@ToString(exclude = "password")
public class LoginRequest {

	@NotBlank(message = "El usuario es obligatorio")
	@Size(max = 50, message = "El usuario no puede superar los 50 caracteres")
	private String username;

	// BCrypt solo usa los primeros 72 bytes: se limita para no hashear entradas enormes.
	@NotBlank(message = "La contraseña es obligatoria")
	@Size(max = 72, message = "La contraseña no puede superar los 72 caracteres")
	private String password;

}
