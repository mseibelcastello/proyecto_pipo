package com.proyecto.pipo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.ToString;

@Data
// La contraseña nunca debe aparecer en un log ni en un toString.
@ToString(exclude = { "password", "token" })
public class RestablecerClaveRequest {

	@NotBlank(message = "Falta el código del link")
	@Size(max = 100, message = "El código del link no es válido")
	private String token;

	@NotBlank(message = "La contraseña es obligatoria")
	@Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres")
	private String password;

}
