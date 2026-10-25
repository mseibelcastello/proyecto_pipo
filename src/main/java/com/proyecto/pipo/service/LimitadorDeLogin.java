package com.proyecto.pipo.service;

import java.time.Clock;
import java.time.Duration;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.proyecto.pipo.exception.DemasiadosIntentosException;

import lombok.extern.slf4j.Slf4j;

// Fallos recientes de login por usuario y por dirección IP. Con los dos límites juntos: el de usuario frena a quien
// prueba muchas contraseñas contra una cuenta, y el de IP a quien prueba una contraseña contra muchas cuentas
// (que el de usuario solo no ve, porque cada cuenta recibe un solo intento).
// El de IP solo funciona si se conoce la IP real de quien llama, y detrás del front (Next) no se conoce salvo que
// haya un proxy inverso que la agregue (ver application.properties): por eso viene apagado (limitePorIp = false).
@Slf4j
@Component
public class LimitadorDeLogin {

	private final VentanaDeFallos fallosPorUsuario;
	private final VentanaDeFallos fallosPorIp;
	private final boolean limitePorIp;

	@Autowired
	public LimitadorDeLogin(@Value("${pipo.login.max-fallos-usuario:5}") int maxFallosUsuario,
			@Value("${pipo.login.max-fallos-ip:20}") int maxFallosIp,
			@Value("${pipo.login.limite-por-ip:false}") boolean limitePorIp,
			@Value("${pipo.login.ventana:15m}") Duration ventana) {
		this(maxFallosUsuario, maxFallosIp, limitePorIp, ventana, Clock.systemUTC());
	}

	LimitadorDeLogin(int maxFallosUsuario, int maxFallosIp, boolean limitePorIp, Duration ventana, Clock reloj) {
		this.fallosPorUsuario = new VentanaDeFallos(maxFallosUsuario, ventana, reloj);
		this.fallosPorIp = new VentanaDeFallos(maxFallosIp, ventana, reloj);
		this.limitePorIp = limitePorIp;
	}

	// Lanza DemasiadosIntentosException si el usuario o (con el límite por IP activo) la dirección están bloqueados.
	public void verificar(String username, String ip) {
		long espera = Math.max(limitePorIp ? fallosPorIp.segundosDeBloqueo(ip) : 0,
				fallosPorUsuario.segundosDeBloqueo(username));
		if (espera > 0) {
			log.warn("Login bloqueado por demasiados intentos fallidos (ip={})", ip);
			throw new DemasiadosIntentosException(espera);
		}
	}

	public void registrarFallo(String username, String ip) {
		fallosPorUsuario.registrar(username);
		if (limitePorIp) {
			fallosPorIp.registrar(ip);
		}
	}

	// Solo se perdona al usuario: si se perdonara también a la dirección, quien tiene una cuenta propia podría
	// "limpiar" su contador entrando con ella entre un intento y otro.
	public void perdonar(String username) {
		fallosPorUsuario.limpiar(username);
	}

}
