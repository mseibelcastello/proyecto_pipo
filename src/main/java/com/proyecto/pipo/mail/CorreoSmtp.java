package com.proyecto.pipo.mail;

import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import lombok.extern.slf4j.Slf4j;

// Envía por el servidor SMTP configurado (spring.mail.*). El log dice a quién se mandó y nunca el contenido:
// los mails traen links de un solo uso.
@Slf4j
public class CorreoSmtp implements Correo {

	private final JavaMailSender sender;
	private final String remitente;

	public CorreoSmtp(JavaMailSender sender, String remitente) {
		this.sender = sender;
		this.remitente = remitente;
	}

	@Override
	public void enviar(String para, String asunto, String texto) {
		SimpleMailMessage mensaje = new SimpleMailMessage();
		mensaje.setFrom(remitente);
		mensaje.setTo(para);
		mensaje.setSubject(asunto);
		mensaje.setText(texto);
		try {
			sender.send(mensaje);
			log.info("Mail enviado: {}", asunto);
		} catch (MailException e) {
			log.error("No se pudo enviar el mail ({}): {}", asunto, e.getClass().getSimpleName());
			throw new CorreoNoDisponibleException("No se pudo enviar el mail", e);
		}
	}

}
