package com.proyecto.pipo.exception;

public class SinStockPrevioException extends RuntimeException {

	public SinStockPrevioException() {
		super("No hay stock de días anteriores para copiar");
	}

}
