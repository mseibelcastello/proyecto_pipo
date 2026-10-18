package com.proyecto.pipo.exception;

public class StockInsuficienteException extends RuntimeException {

	public StockInsuficienteException(Long productoId) {
		super("No hay stock suficiente del producto " + productoId);
	}

}
