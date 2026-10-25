package com.proyecto.pipo.mail;

public class CorreoNoDisponibleException extends RuntimeException {

	public CorreoNoDisponibleException(String mensaje, Throwable causa) {
		super(mensaje, causa);
	}

	public CorreoNoDisponibleException(String mensaje) {
		super(mensaje);
	}

}
