package com.proyecto.pipo.dto;

import com.proyecto.pipo.model.Rol;

// Lo único del usuario que se le muestra al front.
public record UsuarioResponse(String username, Rol rol) {
}
