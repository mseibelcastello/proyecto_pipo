package com.proyecto.pipo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

// El código que viaja en el link del mail.
@Data
public class TokenRequest {

	@NotBlank(message = "Falta el código del link")
	@Size(max = 100, message = "El código del link no es válido")
	private String token;

}
