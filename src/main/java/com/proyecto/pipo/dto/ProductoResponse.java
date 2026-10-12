package com.proyecto.pipo.dto;

import java.math.BigDecimal;

import com.proyecto.pipo.model.Producto;
import com.proyecto.pipo.model.TipoProducto;

// Lo que la API devuelve de un producto. Define qué campos salen hacia afuera,
// sin depender de cómo esté mapeada la entidad en la base.
public record ProductoResponse(Long id, String nombre, BigDecimal precio, TipoProducto tipo) {

	public static ProductoResponse de(Producto producto) {
		return new ProductoResponse(producto.getId(), producto.getNombre(), producto.getPrecio(), producto.getTipo());
	}

}
