package com.proyecto.pipo.controller;

import java.util.HashMap;
import java.util.Map;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.proyecto.pipo.exception.CantidadInferiorAVendidoException;
import com.proyecto.pipo.exception.CredencialesInvalidasException;
import com.proyecto.pipo.exception.CuentaPendienteException;
import com.proyecto.pipo.exception.DemasiadasSolicitudesException;
import com.proyecto.pipo.exception.DemasiadosEnviosException;
import com.proyecto.pipo.exception.EmailExistenteException;
import com.proyecto.pipo.exception.DemasiadosIntentosException;
import com.proyecto.pipo.exception.MailSinVerificarException;
import com.proyecto.pipo.exception.OperacionNoPermitidaException;
import com.proyecto.pipo.exception.ProductoNoEncontradoException;
import com.proyecto.pipo.exception.SinStockPrevioException;
import com.proyecto.pipo.exception.StockInsuficienteException;
import com.proyecto.pipo.exception.TokenInvalidoException;
import com.proyecto.pipo.exception.UsuarioExistenteException;
import com.proyecto.pipo.exception.UsuarioNoEncontradoException;
import com.proyecto.pipo.mail.CorreoNoDisponibleException;

import lombok.extern.slf4j.Slf4j;

// Convierte los errores de validación en un JSON {campo: mensaje} que el front puede mostrar.
// Los logs no incluyen el contenido de la petición, solo qué campos o qué tipo de error fue.
@Slf4j
@RestControllerAdvice
public class ManejadorErrores {

	@ExceptionHandler(MethodArgumentNotValidException.class)
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	public Map<String, String> validacion(MethodArgumentNotValidException ex) {
		Map<String, String> errores = new HashMap<>();
		ex.getBindingResult().getFieldErrors()
				.forEach(error -> errores.putIfAbsent(error.getField(), error.getDefaultMessage()));
		log.debug("Petición rechazada por validación en los campos {}", errores.keySet());
		return errores;
	}

	// JSON mal formado o con un valor que no entra en el tipo (por ejemplo tipo "PASTA").
	@ExceptionHandler(HttpMessageNotReadableException.class)
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	public Map<String, String> cuerpoIlegible(HttpMessageNotReadableException ex) {
		log.warn("Cuerpo de petición ilegible ({})", ex.getClass().getSimpleName());
		return Map.of("general", "El cuerpo de la petición no es válido. Revisá el formato y que el tipo sea PIZZA o EMPANADA");
	}

	@ExceptionHandler(CredencialesInvalidasException.class)
	@ResponseStatus(HttpStatus.UNAUTHORIZED)
	public Map<String, String> credencialesInvalidas(CredencialesInvalidasException ex) {
		return Map.of("general", ex.getMessage());
	}

	// Retry-After le dice al cliente cuántos segundos esperar antes de volver a intentar.
	@ExceptionHandler(DemasiadosIntentosException.class)
	public ResponseEntity<Map<String, String>> demasiadosIntentos(DemasiadosIntentosException ex) {
		return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
				.header(HttpHeaders.RETRY_AFTER, String.valueOf(ex.getSegundos()))
				.body(Map.of("general", ex.getMessage()));
	}

	@ExceptionHandler(ProductoNoEncontradoException.class)
	@ResponseStatus(HttpStatus.NOT_FOUND)
	public Map<String, String> noEncontrado(ProductoNoEncontradoException ex) {
		log.warn("{}", ex.getMessage());
		return Map.of("general", ex.getMessage());
	}

	@ExceptionHandler(CantidadInferiorAVendidoException.class)
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	public Map<String, String> inferiorAVendido(CantidadInferiorAVendidoException ex) {
		return Map.of("general", ex.getMessage());
	}

	@ExceptionHandler(StockInsuficienteException.class)
	@ResponseStatus(HttpStatus.CONFLICT)
	public Map<String, String> stockInsuficiente(StockInsuficienteException ex) {
		log.warn("{}", ex.getMessage());
		return Map.of("general", ex.getMessage());
	}

	@ExceptionHandler(SinStockPrevioException.class)
	@ResponseStatus(HttpStatus.NOT_FOUND)
	public Map<String, String> sinStockPrevio(SinStockPrevioException ex) {
		return Map.of("general", ex.getMessage());
	}

	@ExceptionHandler(CuentaPendienteException.class)
	@ResponseStatus(HttpStatus.FORBIDDEN)
	public Map<String, String> cuentaPendiente(CuentaPendienteException ex) {
		return Map.of("general", ex.getMessage());
	}

	// Va con la clave "username" para que el front lo muestre debajo de ese campo.
	@ExceptionHandler(UsuarioExistenteException.class)
	@ResponseStatus(HttpStatus.CONFLICT)
	public Map<String, String> usuarioExistente(UsuarioExistenteException ex) {
		return Map.of("username", ex.getMessage());
	}

	@ExceptionHandler(DemasiadasSolicitudesException.class)
	@ResponseStatus(HttpStatus.TOO_MANY_REQUESTS)
	public Map<String, String> demasiadasSolicitudes(DemasiadasSolicitudesException ex) {
		return Map.of("general", ex.getMessage());
	}

	@ExceptionHandler(UsuarioNoEncontradoException.class)
	@ResponseStatus(HttpStatus.NOT_FOUND)
	public Map<String, String> usuarioNoEncontrado(UsuarioNoEncontradoException ex) {
		log.warn("{}", ex.getMessage());
		return Map.of("general", ex.getMessage());
	}

	@ExceptionHandler(OperacionNoPermitidaException.class)
	@ResponseStatus(HttpStatus.CONFLICT)
	public Map<String, String> operacionNoPermitida(OperacionNoPermitidaException ex) {
		return Map.of("general", ex.getMessage());
	}

	@ExceptionHandler(MailSinVerificarException.class)
	@ResponseStatus(HttpStatus.FORBIDDEN)
	public Map<String, String> mailSinVerificar(MailSinVerificarException ex) {
		return Map.of("general", ex.getMessage());
	}

	@ExceptionHandler(EmailExistenteException.class)
	@ResponseStatus(HttpStatus.CONFLICT)
	public Map<String, String> emailExistente(EmailExistenteException ex) {
		return Map.of("email", ex.getMessage());
	}

	@ExceptionHandler(DemasiadosEnviosException.class)
	@ResponseStatus(HttpStatus.TOO_MANY_REQUESTS)
	public Map<String, String> demasiadosEnvios(DemasiadosEnviosException ex) {
		return Map.of("general", ex.getMessage());
	}

	@ExceptionHandler(TokenInvalidoException.class)
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	public Map<String, String> tokenInvalido(TokenInvalidoException ex) {
		return Map.of("general", ex.getMessage());
	}

	// Sin servidor de mail (o el servidor lo rechazó): se avisa sin detalles técnicos.
	@ExceptionHandler(CorreoNoDisponibleException.class)
	@ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
	public Map<String, String> correoNoDisponible(CorreoNoDisponibleException ex) {
		log.error("{}", ex.getMessage());
		return Map.of("general", "No pudimos enviar el mail en este momento. Probá de nuevo en un rato");
	}

}
