package com.proyecto.pipo.mail;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

class SegundoPlanoTests {

	@Test
	void sinSegundoPlanoEjecutaEnElMomentoYAcepta() {
		SegundoPlano segundoPlano = new SegundoPlano(false, 1);
		AtomicInteger corridas = new AtomicInteger();

		assertThat(segundoPlano.ejecutar(corridas::incrementAndGet)).isTrue();

		assertThat(corridas).hasValue(1);
	}

	@Test
	void unaTareaQueFallaNoPropagaElError() {
		SegundoPlano segundoPlano = new SegundoPlano(false, 1);

		assertThat(segundoPlano.ejecutar(() -> {
			throw new CorreoNoDisponibleException("caído");
		})).isTrue();
	}

	@Test
	void conLaColaLlenaRechazaLaTareaEnVezDeAcumularla() throws Exception {
		SegundoPlano segundoPlano = new SegundoPlano(true, 2);
		CountDownLatch ocupado = new CountDownLatch(1);
		CountDownLatch liberar = new CountDownLatch(1);
		try {
			// La primera tarea ocupa el único hilo; las dos siguientes llenan la cola.
			assertThat(segundoPlano.ejecutar(() -> {
				ocupado.countDown();
				esperar(liberar);
			})).isTrue();
			assertThat(ocupado.await(5, TimeUnit.SECONDS)).isTrue();
			assertThat(segundoPlano.ejecutar(() -> { })).isTrue();
			assertThat(segundoPlano.ejecutar(() -> { })).isTrue();

			assertThat(segundoPlano.ejecutar(() -> { })).isFalse();
		} finally {
			liberar.countDown();
			segundoPlano.destroy();
		}
	}

	@Test
	void lasTareasAceptadasSeEjecutanEnOtroHilo() throws Exception {
		SegundoPlano segundoPlano = new SegundoPlano(true, 5);
		CountDownLatch hecho = new CountDownLatch(1);
		Thread[] hilo = new Thread[1];
		try {
			segundoPlano.ejecutar(() -> {
				hilo[0] = Thread.currentThread();
				hecho.countDown();
			});

			assertThat(hecho.await(5, TimeUnit.SECONDS)).isTrue();
			assertThat(hilo[0]).isNotSameAs(Thread.currentThread());
		} finally {
			segundoPlano.destroy();
		}
	}

	private static void esperar(CountDownLatch cerrojo) {
		try {
			cerrojo.await(5, TimeUnit.SECONDS);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}

}
