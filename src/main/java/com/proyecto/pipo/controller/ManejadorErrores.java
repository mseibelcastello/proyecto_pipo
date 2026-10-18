package com.proyecto.pipo.controller;

import java.util.HashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.proyecto.pipo.exception.CantidadInferiorAVendidoException;
import com.proyecto.pipo.exception.CredencialesInvalidasException;
import com.proyecto.pipo.exception.DemasiadosIntentosException;
import com.proyecto.pipo.exception.ProductoNoEncontradoException;
import com.proyecto.pipo.exception.SinStockPrevioException;
import com.proyecto.pipo.exception.StockInsuficienteException;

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

	@ExceptionHandler(DemasiadosIntentosException.class)
	@ResponseStatus(HttpStatus.TOO_MANY_REQUESTS)
	public Map<String, String> demasiadosIntentos(DemasiadosIntentosException ex) {
		return Map.of("general", ex.getMessage());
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

}
