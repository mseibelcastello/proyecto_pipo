package com.proyecto.pipo.exception;

// El link no existe, ya se usó o venció: no se distingue, para no dar pistas.
public class TokenInvalidoException extends RuntimeException {

	public TokenInvalidoException() {
		super("El link no es válido o ya venció. Pedí uno nuevo");
	}

}
