package com.proyecto.pipo.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
// El hash nunca debe aparecer en un log ni en un toString.
@ToString(exclude = "passwordHash")
@NoArgsConstructor
@Entity
public class Usuario {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, length = 50)
	private String username;

	// Hash BCrypt, nunca la contraseña en claro.
	@Column(nullable = false, length = 100)
	private String passwordHash;

	// En minúsculas. Es opcional solo para los usuarios que ya existían antes de pedir el mail.
	@Column(unique = true, length = 254)
	private String email;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private Rol rol;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private EstadoUsuario estado;

	// Viaja dentro del JWT: si no coincide con la de la base, el token ya no vale. Ver cerrarSesiones().
	@Column(nullable = false)
	private int versionSesion;

	public Usuario(Long id, String username, String passwordHash, String email, Rol rol, EstadoUsuario estado) {
		this.id = id;
		this.username = username;
		this.passwordHash = passwordHash;
		this.email = email;
		this.rol = rol;
		this.estado = estado;
	}

	// Un usuario sin mail (el admin inicial si no se configura uno, o los de antes de pedirlo).
	public Usuario(Long id, String username, String passwordHash, Rol rol, EstadoUsuario estado) {
		this(id, username, passwordHash, null, rol, estado);
	}

	// Invalida todos los tokens emitidos hasta ahora.
	public void cerrarSesiones() {
		versionSesion++;
	}

}
