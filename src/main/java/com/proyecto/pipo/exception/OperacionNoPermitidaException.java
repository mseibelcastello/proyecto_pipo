package com.proyecto.pipo.exception;

// Una acción de un administrador que no se puede hacer (por ejemplo, eliminarse a sí mismo).
public class OperacionNoPermitidaException extends RuntimeException {

	public OperacionNoPermitidaException(String mensaje) {
		super(mensaje);
	}

}
