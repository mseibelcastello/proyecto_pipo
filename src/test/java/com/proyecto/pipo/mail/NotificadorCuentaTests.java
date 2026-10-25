package com.proyecto.pipo.mail;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class NotificadorCuentaTests {

	private final CorreoEspia.Espia correo = new CorreoEspia.Espia();

	@Test
	void losLinksLlevanLaDireccionDeLaAppSinBarraFinalDoble() {
		NotificadorCuenta notificador = new NotificadorCuenta(correo, "http://pipo.local/");

		notificador.enviarVerificacion("ana@ejemplo.com", "ana", "abc");
		notificador.enviarRecuperacion("ana@ejemplo.com", "ana", "xyz");
		notificador.enviarUsuario("ana@ejemplo.com", "ana");

		assertThat(correo.enviados).extracting(CorreoEspia.Mail::para).containsOnly("ana@ejemplo.com");
		assertThat(correo.enviados.get(0).texto()).contains("http://pipo.local/verificar?token=abc");
		assertThat(correo.enviados.get(1).texto()).contains("http://pipo.local/restablecer?token=xyz");
		assertThat(correo.enviados.get(2).texto()).contains("http://pipo.local/login").contains("ana");
	}

}
