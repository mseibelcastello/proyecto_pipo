package com.proyecto.pipo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

// Para pedir un mail de recuperación: el mail con el que se registró la cuenta.
@Data
public class EmailRequest {

	// Formato mínimo (algo@dominio.ext, sin espacios): quien lo confirma de verdad es el mail que se le manda.
	public static final String FORMATO_EMAIL = "[^@\\s]+@[^@\\s]+\\.[^@\\s]+";

	@NotBlank(message = "El mail es obligatorio")
	@Size(max = 254, message = "El mail no puede superar los 254 caracteres")
	@Pattern(regexp = FORMATO_EMAIL, message = "El mail no es válido")
	private String email;

}
