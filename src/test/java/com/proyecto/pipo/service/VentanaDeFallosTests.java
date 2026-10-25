package com.proyecto.pipo.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

class VentanaDeFallosTests {

	// Un reloj que se mueve cuando el test lo pide.
	private static final class RelojManual extends Clock {
		private Instant ahora = Instant.parse("2026-10-25T12:00:00Z");

		void avanzar(Duration tiempo) {
			ahora = ahora.plus(tiempo);
		}

		@Override
		public Instant instant() {
			return ahora;
		}

		@Override
		public java.time.ZoneId getZone() {
			return ZoneOffset.UTC;
		}

		@Override
		public Clock withZone(java.time.ZoneId zone) {
			return this;
		}
	}

	private final RelojManual reloj = new RelojManual();
	private final VentanaDeFallos ventana = new VentanaDeFallos(3, Duration.ofMinutes(15), reloj);

	@Test
	void sinFallosNoHayBloqueo() {
		assertThat(ventana.segundosDeBloqueo("ana")).isZero();
	}

	@Test
	void conMenosFallosQueElMaximoNoHayBloqueo() {
		ventana.registrar("ana");
		ventana.registrar("ana");

		assertThat(ventana.segundosDeBloqueo("ana")).isZero();
	}

	@Test
	void alLlegarAlMaximoQuedaBloqueadoYDiceCuantoFalta() {
		ventana.registrar("ana");
		ventana.registrar("ana");
		ventana.registrar("ana");

		assertThat(ventana.segundosDeBloqueo("ana")).isBetween(14L * 60, 15L * 60 + 1);
	}

	@Test
	void cadaClaveTieneSuPropioContador() {
		for (int i = 0; i < 3; i++) {
			ventana.registrar("ana");
		}

		assertThat(ventana.segundosDeBloqueo("ana")).isPositive();
		assertThat(ventana.segundosDeBloqueo("beto")).isZero();
	}

	@Test
	void pasadaLaVentanaSeDesbloquea() {
		for (int i = 0; i < 3; i++) {
			ventana.registrar("ana");
		}

		reloj.avanzar(Duration.ofMinutes(15).plusSeconds(1));

		assertThat(ventana.segundosDeBloqueo("ana")).isZero();
	}

	@Test
	void losFallosVencenDeAUnoYElBloqueoSeLevantaCuandoVenceElPrimero() {
		ventana.registrar("ana");
		reloj.avanzar(Duration.ofMinutes(10));
		ventana.registrar("ana");
		ventana.registrar("ana");
		assertThat(ventana.segundosDeBloqueo("ana")).isPositive();

		// A los 15 minutos del primer fallo ese deja de contar; quedan 2 y se puede intentar de nuevo.
		reloj.avanzar(Duration.ofMinutes(5).plusSeconds(1));

		assertThat(ventana.segundosDeBloqueo("ana")).isZero();
	}

	@Test
	void limpiarBorraLosFallos() {
		for (int i = 0; i < 3; i++) {
			ventana.registrar("ana");
		}

		ventana.limpiar("ana");

		assertThat(ventana.segundosDeBloqueo("ana")).isZero();
	}

	@Test
	void seguirFallandoDuranteElBloqueoNoLoAlargaParaSiempre() {
		for (int i = 0; i < 3; i++) {
			ventana.registrar("ana");
		}
		long antes = ventana.segundosDeBloqueo("ana");

		reloj.avanzar(Duration.ofMinutes(5));
		ventana.registrar("ana");

		// Sigue bloqueado, pero por el mismo plazo original más lo que tarde en vencer el fallo de más.
		assertThat(ventana.segundosDeBloqueo("ana")).isPositive().isLessThanOrEqualTo(antes);
	}

}
