package com.proyecto.pipo.mail;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mock.env.MockEnvironment;

class CorreoConfigTests {

	private final CorreoConfig config = new CorreoConfig();

	@SuppressWarnings("unchecked")
	private ObjectProvider<JavaMailSender> con(JavaMailSender sender) {
		ObjectProvider<JavaMailSender> proveedor = mock(ObjectProvider.class);
		org.mockito.Mockito.when(proveedor.getIfAvailable()).thenReturn(sender);
		return proveedor;
	}

	private static MockEnvironment perfil(String... perfiles) {
		MockEnvironment entorno = new MockEnvironment();
		entorno.setActiveProfiles(perfiles);
		return entorno;
	}

	@Test
	void conSmtpConfiguradoSeEnviaPorSmtpDesdeElRemitenteIndicado() {
		JavaMailSender sender = mock(JavaMailSender.class);

		Correo correo = config.correo(con(sender), perfil("prod"), "pipo@ejemplo.com", "usuario-smtp");
		correo.enviar("ana@ejemplo.com", "Asunto", "Texto");

		ArgumentCaptor<SimpleMailMessage> enviado = ArgumentCaptor.forClass(SimpleMailMessage.class);
		verify(sender).send(enviado.capture());
		assertThat(enviado.getValue().getFrom()).isEqualTo("pipo@ejemplo.com");
		assertThat(enviado.getValue().getTo()).containsExactly("ana@ejemplo.com");
		assertThat(enviado.getValue().getSubject()).isEqualTo("Asunto");
	}

	@Test
	void sinRemitenteIndicadoSeUsaElUsuarioDelSmtp() {
		JavaMailSender sender = mock(JavaMailSender.class);

		config.correo(con(sender), perfil("prod"), "", "usuario-smtp@gmail.com").enviar("a@b.com", "x", "y");

		ArgumentCaptor<SimpleMailMessage> enviado = ArgumentCaptor.forClass(SimpleMailMessage.class);
		verify(sender).send(enviado.capture());
		assertThat(enviado.getValue().getFrom()).isEqualTo("usuario-smtp@gmail.com");
	}

	@Test
	void siElServidorRechazaElMailSeLanzaUnErrorSinDetallesTecnicos() {
		JavaMailSender sender = mock(JavaMailSender.class);
		org.mockito.Mockito.doThrow(new org.springframework.mail.MailSendException("535 credenciales")).when(sender)
				.send(org.mockito.ArgumentMatchers.any(SimpleMailMessage.class));

		Correo correo = config.correo(con(sender), perfil("prod"), "pipo@ejemplo.com", "");

		assertThatThrownBy(() -> correo.enviar("a@b.com", "x", "y"))
				.isInstanceOf(CorreoNoDisponibleException.class)
				.hasMessageNotContaining("535");
	}

	@Test
	void enDesarrolloSinSmtpLosMailsSalenPorElLog() {
		assertThat(config.correo(con(null), perfil("dev"), "", "")).isInstanceOf(CorreoEnLog.class);
	}

	@Test
	void fueraDeDesarrolloSinSmtpNoSePuedeEnviarYNoSeEscribeNadaEnElLog() {
		Correo correo = config.correo(con(null), perfil("prod"), "", "");

		assertThat(correo).isInstanceOf(CorreoNoConfigurado.class);
		assertThatThrownBy(() -> correo.enviar("a@b.com", "x", "link-secreto"))
				.isInstanceOf(CorreoNoDisponibleException.class)
				.hasMessageNotContaining("link-secreto");
	}

}
