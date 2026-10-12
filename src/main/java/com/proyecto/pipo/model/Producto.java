package com.proyecto.pipo.model;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

// Sin @Data: en una entidad JPA, equals/hashCode sobre todos los campos (incluido el id
// autogenerado) cambia después de guardar y rompe colecciones y proxies de Hibernate.
@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
@Entity
public class Producto {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	// Los límites coinciden con las validaciones de ProductoRequest.
	@Column(nullable = false, length = 100)
	private String nombre;

	@Column(nullable = false, precision = 12, scale = 2)
	private BigDecimal precio;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private TipoProducto tipo;

}
