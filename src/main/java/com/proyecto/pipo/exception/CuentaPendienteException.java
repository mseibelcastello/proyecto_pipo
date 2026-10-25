package com.proyecto.pipo.exception;

// Se lanza solo si la contraseña era correcta: decirlo antes le confirmaría a un atacante que el usuario existe.
public class CuentaPendienteException extends RuntimeException {

	public CuentaPendienteException() {
		super("Tu cuenta todavía no fue aceptada por un administrador");
	}

}
