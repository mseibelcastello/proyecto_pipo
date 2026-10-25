package com.proyecto.pipo.mail;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;

// Manda los mails de recuperación sin hacer esperar la respuesta: si tardara más cuando el mail existe que
// cuando no, midiendo el tiempo se podría averiguar qué mails están registrados. Un error al enviar se
// registra pero no cambia la respuesta. En los tests (pipo.mail.asincrono=false) se ejecuta en el momento.
@Slf4j
@Component
public class SegundoPlano implements DisposableBean {

	private final ExecutorService ejecutor;

	public SegundoPlano(@Value("${pipo.mail.asincrono:true}") boolean asincrono) {
		this.ejecutor = asincrono ? Executors.newSingleThreadExecutor(tarea -> {
			Thread hilo = new Thread(tarea, "envio-de-mails");
			hilo.setDaemon(true);
			return hilo;
		}) : null;
	}

	public void ejecutar(Runnable tarea) {
		Runnable seguro = () -> {
			try {
				tarea.run();
			} catch (RuntimeException e) {
				log.error("Falló un envío de mail: {}", e.getClass().getSimpleName());
			}
		};
		if (ejecutor == null) {
			seguro.run();
		} else {
			ejecutor.execute(seguro);
		}
	}

	@Override
	public void destroy() {
		if (ejecutor != null) {
			ejecutor.shutdown();
		}
	}

}
