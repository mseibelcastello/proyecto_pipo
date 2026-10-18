package com.proyecto.pipo.exception;

public class CantidadInferiorAVendidoException extends RuntimeException {

	public CantidadInferiorAVendidoException(Long productoId, int vendido) {
		super("El producto " + productoId + " ya vendió " + vendido + " unidades hoy: el stock no puede ser menor");
	}

}
