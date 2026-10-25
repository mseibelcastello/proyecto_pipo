package com.proyecto.pipo.mail;

import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;

// Manda los mails sin hacer esperar la respuesta: si tardara más cuando el mail existe que cuando no, midiendo el
// tiempo se podría averiguar qué mails están registrados (recuperación), y con el SMTP caído se colgarían los hilos
// de Tomcat (registro). Un solo hilo y una cola acotada: si se llena, el envío se rechaza en vez de acumular sin
// límite. Un error al enviar se registra pero no cambia la respuesta. En los tests (pipo.mail.asincrono=false) se
// ejecuta en el momento.
@Slf4j
@Component
public class SegundoPlano implements DisposableBean {

	private final ThreadPoolExecutor ejecutor;

	public SegundoPlano(@Value("${pipo.mail.asincrono:true}") boolean asincrono,
			@Value("${pipo.mail.cola-maxima:100}") int capacidadDeCola) {
		this.ejecutor = asincrono ? new ThreadPoolExecutor(1, 1, 0L, TimeUnit.MILLISECONDS,
				new LinkedBlockingQueue<>(capacidadDeCola), tarea -> {
					Thread hilo = new Thread(tarea, "envio-de-mails");
					hilo.setDaemon(true);
					return hilo;
				}) : null;
	}

	// false si la cola está llena y la tarea se descartó; true si se ejecutó o quedó en la cola.
	public boolean ejecutar(Runnable tarea) {
		Runnable segura = () -> {
			try {
				tarea.run();
			} catch (RuntimeException e) {
				log.warn("Falló un envío de mail: {}", e.getClass().getSimpleName());
			}
		};
		if (ejecutor == null) {
			segura.run();
			return true;
		}
		try {
			ejecutor.execute(segura);
			return true;
		} catch (RejectedExecutionException e) {
			log.warn("Cola de mails llena: se descarta un envío");
			return false;
		}
	}

	@Override
	public void destroy() {
		if (ejecutor != null) {
			ejecutor.shutdown();
		}
	}

}
