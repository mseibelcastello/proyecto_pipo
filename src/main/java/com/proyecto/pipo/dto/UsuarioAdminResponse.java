package com.proyecto.pipo.dto;

import com.proyecto.pipo.model.EstadoUsuario;
import com.proyecto.pipo.model.Rol;
import com.proyecto.pipo.model.Usuario;

// Lo que ve un administrador de cada usuario. Nunca incluye la contraseña ni su hash.
public record UsuarioAdminResponse(Long id, String username, String email, Rol rol, EstadoUsuario estado) {

	public static UsuarioAdminResponse de(Usuario usuario) {
		return new UsuarioAdminResponse(usuario.getId(), usuario.getUsername(), usuario.getEmail(), usuario.getRol(),
				usuario.getEstado());
	}

}
