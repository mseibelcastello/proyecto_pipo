package com.proyecto.pipo.dto;

import com.proyecto.pipo.model.Rol;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

// Para aceptar una solicitud (con el rol que se le da) o para cambiarle el rol a un usuario activo.
@Data
public class CambioRolRequest {

	@NotNull(message = "El rol es obligatorio")
	private Rol rol;

}
