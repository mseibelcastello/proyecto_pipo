package com.proyecto.pipo.dto;

import java.time.LocalDate;

import com.proyecto.pipo.model.Producto;
import com.proyecto.pipo.model.StockDiario;
import com.proyecto.pipo.model.TipoProducto;

// Lo que la API devuelve del stock de un producto. Si todavía no se cargó, las cantidades son 0.
// La fecha es el día del stock según el servidor: el front la muestra tal cual, sin calcularla con su reloj.
public record StockResponse(Long productoId, String nombre, TipoProducto tipo, LocalDate fecha, int cantidadInicial,
		int cantidadDisponible) {

	public static StockResponse de(Producto producto, StockDiario stock, LocalDate fecha) {
		return new StockResponse(producto.getId(), producto.getNombre(), producto.getTipo(), fecha,
				stock == null ? 0 : stock.getCantidadInicial(),
				stock == null ? 0 : stock.getCantidadDisponible());
	}

}
