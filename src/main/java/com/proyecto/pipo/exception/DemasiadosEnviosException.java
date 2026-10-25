package com.proyecto.pipo.exception;

public class DemasiadosEnviosException extends RuntimeException {

	public DemasiadosEnviosException() {
		super("Ya te mandamos un mail hace un momento. Esperá un minuto y probá de nuevo");
	}

}
