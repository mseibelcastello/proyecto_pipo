package com.proyecto.pipo.mail;

// Manda un mail de texto. Hay tres formas según la configuración (ver CorreoConfig): por SMTP, solo al log
// (desarrollo) o sin configurar.
public interface Correo {

	void enviar(String para, String asunto, String texto);

}
