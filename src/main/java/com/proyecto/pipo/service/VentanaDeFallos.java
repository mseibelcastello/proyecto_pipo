package com.proyecto.pipo.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Map;

// Cuenta los intentos fallidos recientes de cada "clave" (un usuario o una IP) en una ventana de tiempo que se va
// moviendo: pasados "ventana" desde un fallo, ese fallo deja de contar. Con "max" fallos dentro de la ventana, la
// clave queda bloqueada hasta que alguno venza. Vive en memoria (se pierde al reiniciar) y está acotado, para que
// probar miles de claves inventadas no llene la memoria.
final class VentanaDeFallos {

	private static final int MAX_CLAVES_RECORDADAS = 10_000;

	private final int max;
	private final Duration ventana;
	private final Clock reloj;

	private final Map<String, Deque<Instant>> fallos = new LinkedHashMap<>(16, 0.75f, true) {
		@Override
		protected boolean removeEldestEntry(Map.Entry<String, Deque<Instant>> eldest) {
			return size() > MAX_CLAVES_RECORDADAS;
		}
	};

	VentanaDeFallos(int max, Duration ventana, Clock reloj) {
		this.max = max;
		this.ventana = ventana;
		this.reloj = reloj;
	}

	// Cuántos segundos faltan para poder volver a intentar; 0 si la clave no está bloqueada.
	synchronized long segundosDeBloqueo(String clave) {
		Deque<Instant> recientes = fallos.get(clave);
		if (recientes == null) {
			return 0;
		}
		Instant ahora = reloj.instant();
		descartarViejos(recientes, ahora);
		if (recientes.size() < max) {
			return 0;
		}
		// Hay que esperar a que venzan los fallos de más: el que está en esa posición marca cuándo se desbloquea.
		Instant desbloqueo = recientes.stream().skip(recientes.size() - max).findFirst().orElseThrow().plus(ventana);
		return Math.max(1, Duration.between(ahora, desbloqueo).toSeconds() + 1);
	}

	synchronized void registrar(String clave) {
		Deque<Instant> recientes = fallos.computeIfAbsent(clave, k -> new ArrayDeque<>());
		Instant ahora = reloj.instant();
		descartarViejos(recientes, ahora);
		recientes.addLast(ahora);
	}

	synchronized void limpiar(String clave) {
		fallos.remove(clave);
	}

	private void descartarViejos(Deque<Instant> recientes, Instant ahora) {
		Instant limite = ahora.minus(ventana);
		while (!recientes.isEmpty() && recientes.peekFirst().isBefore(limite)) {
			recientes.removeFirst();
		}
	}

}
