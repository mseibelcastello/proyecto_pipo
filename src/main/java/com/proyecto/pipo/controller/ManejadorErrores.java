package com.proyecto.pipo.controller;

import java.util.HashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.proyecto.pipo.exception.ProductoNoEncontradoException;

// Convierte los errores de validación en un JSON {campo: mensaje} que el front puede mostrar.
@RestControllerAdvice
public class ManejadorErrores {

	@ExceptionHandler(MethodArgumentNotValidException.class)
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	public Map<String, String> validacion(MethodArgumentNotValidException ex) {
		Map<String, String> errores = new HashMap<>();
		ex.getBindingResult().getFieldErrors()
				.forEach(error -> errores.putIfAbsent(error.getField(), error.getDefaultMessage()));
		return errores;
	}

	// JSON mal formado o con un valor que no entra en el tipo (por ejemplo tipo "PASTA").
	@ExceptionHandler(HttpMessageNotReadableException.class)
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	public Map<String, String> cuerpoIlegible(HttpMessageNotReadableException ex) {
		return Map.of("general", "El cuerpo de la petición no es válido. Revisá el formato y que el tipo sea PIZZA o EMPANADA");
	}

	@ExceptionHandler(ProductoNoEncontradoException.class)
	@ResponseStatus(HttpStatus.NOT_FOUND)
	public Map<String, String> noEncontrado(ProductoNoEncontradoException ex) {
		return Map.of("general", ex.getMessage());
	}

}
