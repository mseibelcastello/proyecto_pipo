package com.proyecto.pipo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.ToString;

@Data
// La contraseña nunca debe aparecer en un log ni en un toString.
@ToString(exclude = "password")
public class RegistroRequest {

	@NotBlank(message = "El usuario es obligatorio")
	@Size(min = 3, max = 50, message = "El usuario debe tener entre 3 y 50 caracteres")
	@Pattern(regexp = "[A-Za-z0-9._-]*", message = "El usuario solo puede tener letras, números, punto, guion y guion bajo")
	private String username;

	// Pide el mismo formato que EmailRequest: algo@dominio.ext, sin espacios.
	@NotBlank(message = "El mail es obligatorio")
	@Size(max = 254, message = "El mail no puede superar los 254 caracteres")
	@Pattern(regexp = EmailRequest.FORMATO_EMAIL, message = "El mail no es válido")
	private String email;

	// BCrypt solo usa los primeros 72 bytes: se limita para no hashear entradas enormes.
	@NotBlank(message = "La contraseña es obligatoria")
	@Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres")
	private String password;

}
