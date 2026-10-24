package com.proyecto.pipo.dto;

import com.proyecto.pipo.model.Producto;
import com.proyecto.pipo.model.StockDiario;
import com.proyecto.pipo.model.TipoProducto;

// Lo que la API devuelve del stock de un producto. Si todavía no se cargó, las cantidades son 0.
public record StockResponse(Long productoId, String nombre, TipoProducto tipo, int cantidadInicial,
		int cantidadDisponible) {

	public static StockResponse de(Producto producto, StockDiario stock) {
		return new StockResponse(producto.getId(), producto.getNombre(), producto.getTipo(),
				stock == null ? 0 : stock.getCantidadInicial(),
				stock == null ? 0 : stock.getCantidadDisponible());
	}

}
