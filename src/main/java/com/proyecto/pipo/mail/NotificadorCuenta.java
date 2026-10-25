package com.proyecto.pipo.mail;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

// Los mails de la cuenta (confirmar el mail, cambiar la contraseña, recordar el usuario) y el link a la app que
// llevan. Manda en el momento: quien lo usa decide si lo hace en segundo plano (ver SegundoPlano).
@Component
public class NotificadorCuenta {

	private final Correo correo;
	private final String urlApp;

	public NotificadorCuenta(Correo correo, @Value("${pipo.app.url:http://localhost:3000}") String urlApp) {
		this.correo = correo;
		this.urlApp = urlApp.endsWith("/") ? urlApp.substring(0, urlApp.length() - 1) : urlApp;
	}

	public void enviarVerificacion(String para, String username, String codigo) {
		correo.enviar(para, "Confirmá tu mail en Pipo", """
				Hola %s,

				Para terminar de pedir tu cuenta en Pipo, confirmá tu mail entrando a este link (dura 24 horas):

				%s/verificar?token=%s

				Después de confirmarlo, un administrador va a revisar tu solicitud.

				Si no pediste esta cuenta, ignorá este mail.
				""".formatted(username, urlApp, codigo));
	}

	public void enviarRecuperacion(String para, String username, String codigo) {
		correo.enviar(para, "Cambiá tu contraseña de Pipo", """
				Hola %s,

				Pediste cambiar tu contraseña. Entrá a este link para elegir una nueva (dura 1 hora y se puede usar una sola vez):

				%s/restablecer?token=%s

				Si no fuiste vos, ignorá este mail: tu contraseña sigue igual.
				""".formatted(username, urlApp, codigo));
	}

	public void enviarUsuario(String para, String username) {
		correo.enviar(para, "Tu usuario de Pipo", """
				Hola,

				Pediste que te recordemos tu usuario de Pipo. Es:

				%s

				Entrá desde %s/login. Si no fuiste vos, ignorá este mail.
				""".formatted(username, urlApp));
	}

}
