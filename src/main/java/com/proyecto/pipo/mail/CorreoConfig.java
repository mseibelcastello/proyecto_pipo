package com.proyecto.pipo.mail;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.mail.javamail.JavaMailSender;

import lombok.extern.slf4j.Slf4j;

// Elige cómo se mandan los mails. Con spring.mail.host definido (variable SPRING_MAIL_HOST) se usa SMTP;
// si no, en "dev" se escriben en el log y en cualquier otro perfil no se puede enviar.
@Slf4j
@Configuration
public class CorreoConfig {

	@Bean
	Correo correo(ObjectProvider<JavaMailSender> sender, Environment entorno,
			@Value("${pipo.mail.from:}") String desde,
			@Value("${spring.mail.username:}") String usuarioSmtp) {
		JavaMailSender disponible = sender.getIfAvailable();
		if (disponible != null) {
			String remitente = desde.isBlank() ? usuarioSmtp : desde;
			log.info("Los mails se envían por SMTP");
			return new CorreoSmtp(disponible, remitente);
		}
		if (entorno.acceptsProfiles(Profiles.of("dev"))) {
			log.warn("No hay SMTP configurado: los mails se muestran en el log (solo desarrollo)");
			return new CorreoEnLog();
		}
		log.error("No hay SMTP configurado: no se van a poder mandar mails de verificación ni de recuperación");
		return new CorreoNoConfigurado();
	}

}
