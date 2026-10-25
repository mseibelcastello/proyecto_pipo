package com.proyecto.pipo.exception;

public class DemasiadasSolicitudesException extends RuntimeException {

	public DemasiadasSolicitudesException() {
		super("Hay demasiadas solicitudes sin responder. Avisale a un administrador");
	}

}
