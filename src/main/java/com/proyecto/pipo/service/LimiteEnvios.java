package com.proyecto.pipo.service;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

// Un mismo mail no recibe más de un envío por cada "pipo.mail.espera": evita que alguien use la app para llenar de
// mails a otra persona. En memoria (se pierde al reiniciar) y acotado, para que probar miles de mails inventados
// no llene la memoria.
@Component
public class LimiteEnvios {

	private static final int MAX_RECORDADOS = 10_000;

	private final Duration espera;

	private final Map<String, Instant> ultimos = new LinkedHashMap<>(16, 0.75f, true) {
		@Override
		protected boolean removeEldestEntry(Map.Entry<String, Instant> eldest) {
			return size() > MAX_RECORDADOS;
		}
	};

	public LimiteEnvios(@Value("${pipo.mail.espera:30s}") Duration espera) {
		this.espera = espera;
	}

	// true si se puede enviar (y lo anota); false si todavía no pasó la espera desde el último envío.
	public synchronized boolean permitir(String email) {
		Instant ahora = Instant.now();
		Instant ultimo = ultimos.get(email);
		if (ultimo != null && ultimo.plus(espera).isAfter(ahora)) {
			return false;
		}
		ultimos.put(email, ahora);
		return true;
	}

	// Devuelve la cuota de un envío que al final no se hizo (por ejemplo, la cola de mails estaba llena).
	public synchronized void liberar(String email) {
		ultimos.remove(email);
	}

}
