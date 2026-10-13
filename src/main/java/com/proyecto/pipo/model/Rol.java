package com.proyecto.pipo.model;

// Por ahora todos los roles pueden usar toda la API (basta con estar logueado).
// Las restricciones por rol se agregan después con @PreAuthorize("hasRole('ADMIN')").
public enum Rol {
	ADMIN,
	DUENIO,
	COCINA
}
