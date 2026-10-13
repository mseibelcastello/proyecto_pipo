package com.proyecto.pipo.exception;

public class DemasiadosIntentosException extends RuntimeException {

	public DemasiadosIntentosException() {
		super("Demasiados intentos fallidos. Probá de nuevo en unos minutos");
	}

}
