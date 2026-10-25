package com.proyecto.pipo.mail;

// Fuera de desarrollo, sin SMTP: no se puede mandar nada. Falla con un mensaje claro en vez de escribir
// los links en el log.
public class CorreoNoConfigurado implements Correo {

	@Override
	public void enviar(String para, String asunto, String texto) {
		throw new CorreoNoDisponibleException(
				"No hay un servidor de mail configurado (SPRING_MAIL_HOST, SPRING_MAIL_USERNAME y SPRING_MAIL_PASSWORD)");
	}

}
