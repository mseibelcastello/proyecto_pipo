package com.proyecto.pipo.exception;

public class UsuarioExistenteException extends RuntimeException {

	public UsuarioExistenteException() {
		super("Ese nombre de usuario ya está en uso");
	}

}
