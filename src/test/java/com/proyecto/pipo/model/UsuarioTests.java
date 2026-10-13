package com.proyecto.pipo.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class UsuarioTests {

	@Test
	void elHashNoApareceEnElToString() {
		Usuario usuario = new Usuario(1L, "ana", "$2a$10$hash-que-no-debe-salir-en-un-log", Rol.ADMIN);

		assertThat(usuario.toString()).contains("ana").doesNotContain("hash-que-no-debe-salir");
	}

	@Test
	void existenLosTresRolesDelNegocio() {
		assertThat(Rol.values()).containsExactly(Rol.ADMIN, Rol.DUENIO, Rol.COCINA);
	}

}
