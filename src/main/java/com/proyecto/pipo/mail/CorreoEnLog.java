package com.proyecto.pipo.mail;

import lombok.extern.slf4j.Slf4j;

// Solo para desarrollo, cuando no hay SMTP configurado: en vez de mandar el mail, lo muestra en el log para
// poder copiar el link y probar el flujo.
@Slf4j
public class CorreoEnLog implements Correo {

	@Override
	public void enviar(String para, String asunto, String texto) {
		log.warn("MAIL (no se envía, no hay SMTP configurado) -> para: {}  asunto: {}\n{}", para, asunto, texto);
	}

}
