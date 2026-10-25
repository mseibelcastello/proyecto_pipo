package com.proyecto.pipo.exception;

// Igual que CuentaPendienteException, se lanza solo con la contraseña ya comprobada.
public class MailSinVerificarException extends RuntimeException {

	public MailSinVerificarException() {
		super("Todavía no confirmaste tu mail. Revisá tu casilla y tocá el link que te mandamos");
	}

}
