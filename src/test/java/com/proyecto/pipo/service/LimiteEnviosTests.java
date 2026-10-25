package com.proyecto.pipo.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;

import org.junit.jupiter.api.Test;

class LimiteEnviosTests {

	@Test
	void elPrimerEnvioPasaYElSegundoSeguidoNo() {
		LimiteEnvios limite = new LimiteEnvios(Duration.ofMinutes(1));

		assertThat(limite.permitir("ana@ejemplo.com")).isTrue();
		assertThat(limite.permitir("ana@ejemplo.com")).isFalse();
	}

	@Test
	void cadaMailTieneSuPropioLimite() {
		LimiteEnvios limite = new LimiteEnvios(Duration.ofMinutes(1));

		assertThat(limite.permitir("ana@ejemplo.com")).isTrue();
		assertThat(limite.permitir("beto@ejemplo.com")).isTrue();
	}

	@Test
	void sinEsperaConfiguradaSiemprePasa() {
		LimiteEnvios limite = new LimiteEnvios(Duration.ZERO);

		assertThat(limite.permitir("ana@ejemplo.com")).isTrue();
		assertThat(limite.permitir("ana@ejemplo.com")).isTrue();
	}

	@Test
	void liberarDevuelveLaCuotaDeUnEnvioQueNoSeHizo() {
		LimiteEnvios limite = new LimiteEnvios(Duration.ofMinutes(1));
		limite.permitir("ana@ejemplo.com");

		limite.liberar("ana@ejemplo.com");

		assertThat(limite.permitir("ana@ejemplo.com")).isTrue();
	}

}
