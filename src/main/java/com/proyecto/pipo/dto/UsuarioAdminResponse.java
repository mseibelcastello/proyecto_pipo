package com.proyecto.pipo.dto;

import com.proyecto.pipo.model.EstadoUsuario;
import com.proyecto.pipo.model.Rol;
import com.proyecto.pipo.model.Usuario;

// Lo que ve un administrador de cada usuario. Nunca incluye la contraseña ni su hash.
// venceEn (milisegundos desde 1970) solo viene para quien todavía no confirmó el mail: cuándo vence su link.
public record UsuarioAdminResponse(Long id, String username, String email, Rol rol, EstadoUsuario estado,
		Long venceEn) {

	public static UsuarioAdminResponse de(Usuario usuario) {
		return de(usuario, null);
	}

	public static UsuarioAdminResponse de(Usuario usuario, Long venceEn) {
		return new UsuarioAdminResponse(usuario.getId(), usuario.getUsername(), usuario.getEmail(), usuario.getRol(),
				usuario.getEstado(), venceEn);
	}

}
