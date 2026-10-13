package com.proyecto.pipo.exception;

// Mensaje genérico a propósito: no revela si falló el usuario o la contraseña.
public class CredencialesInvalidasException extends RuntimeException {

	public CredencialesInvalidasException() {
		super("Usuario o contraseña incorrectos");
	}

}
