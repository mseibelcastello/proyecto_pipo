package com.proyecto.pipo.mail;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

// Reemplaza al envío real en los tests de integración: guarda los mails en una lista para poder leer el link.
@TestConfiguration
public class CorreoEspia {

	public record Mail(String para, String asunto, String texto) {

		private static final Pattern TOKEN = Pattern.compile("token=([A-Za-z0-9_-]+)");

		// El código que viaja en el link del mail.
		public String token() {
			Matcher m = TOKEN.matcher(texto);
			if (!m.find()) {
				throw new IllegalStateException("El mail no trae un link con código: " + texto);
			}
			return m.group(1);
		}
	}

	public static class Espia implements Correo {

		public final List<Mail> enviados = new CopyOnWriteArrayList<>();
		public volatile boolean fallar;

		@Override
		public void enviar(String para, String asunto, String texto) {
			if (fallar) {
				throw new CorreoNoDisponibleException("servidor caído");
			}
			enviados.add(new Mail(para, asunto, texto));
		}

		public Mail ultimo() {
			return enviados.get(enviados.size() - 1);
		}
	}

	@Bean
	@Primary
	Espia correoEspia() {
		return new Espia();
	}

}
