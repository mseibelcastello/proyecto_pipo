package com.proyecto.pipo.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Un link de un solo uso. De él solo se guarda el hash (SHA-256) del código que viaja en el mail: con la base
// a la vista no se puede armar un link válido.
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
public class TokenUsuario {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "usuario_id", nullable = false)
	private Usuario usuario;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private TipoToken tipo;

	@Column(nullable = false, unique = true, length = 64)
	private String hash;

	// Milisegundos desde 1970 (un número simple evita problemas de formato de fechas en SQLite).
	@Column(nullable = false)
	private long venceEn;

}
