package com.proyecto.pipo.dto;

import java.math.BigDecimal;

import com.proyecto.pipo.model.TipoProducto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

// Datos que llegan desde el front para crear un producto.
@Data
public class ProductoRequest {

	@NotBlank(message = "El nombre es obligatorio")
	@Size(max = 100, message = "El nombre no puede superar los 100 caracteres")
	private String nombre;

	@NotNull(message = "El precio es obligatorio")
	@Positive(message = "El precio debe ser mayor a cero")
	@Digits(integer = 10, fraction = 2, message = "El precio admite hasta 2 decimales")
	private BigDecimal precio;

	@NotNull(message = "El tipo es obligatorio")
	private TipoProducto tipo;

}
