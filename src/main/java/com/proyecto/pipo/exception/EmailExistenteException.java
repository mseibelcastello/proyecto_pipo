package com.proyecto.pipo.exception;

public class EmailExistenteException extends RuntimeException {

	public EmailExistenteException() {
		super("Ese mail ya está registrado");
	}

}
