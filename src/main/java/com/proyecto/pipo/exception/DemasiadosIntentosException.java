package com.proyecto.pipo.exception;

public class DemasiadosIntentosException extends RuntimeException {

	private final long segundos;

	// segundos: cuánto falta para poder volver a intentar. No dice si el bloqueo es del usuario o de la dirección
	// de quien lo intenta: que no se pueda averiguar cuál es el límite que se alcanzó.
	public DemasiadosIntentosException(long segundos) {
		super("Demasiados intentos fallidos. Probá de nuevo en " + descripcion(segundos));
		this.segundos = segundos;
	}

	public long getSegundos() {
		return segundos;
	}

	// "1 minuto", "5 minutos", "30 segundos".
	static String descripcion(long segundos) {
		if (segundos < 60) {
			return segundos + (segundos == 1 ? " segundo" : " segundos");
		}
		long minutos = (segundos + 59) / 60;
		return minutos + (minutos == 1 ? " minuto" : " minutos");
	}

}
