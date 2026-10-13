package com.proyecto.pipo.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.proyecto.pipo.model.TipoProducto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

class ProductoRequestTests {

	private static ValidatorFactory fabrica;
	private static Validator validador;

	@BeforeAll
	static void crearValidador() {
		fabrica = Validation.buildDefaultValidatorFactory();
		validador = fabrica.getValidator();
	}

	@AfterAll
	static void cerrarValidador() {
		fabrica.close();
	}

	private ProductoRequest request(String nombre, String precio, TipoProducto tipo) {
		ProductoRequest datos = new ProductoRequest();
		datos.setNombre(nombre);
		datos.setPrecio(precio == null ? null : new BigDecimal(precio));
		datos.setTipo(tipo);
		return datos;
	}

	private Set<String> mensajes(ProductoRequest datos) {
		return validador.validate(datos).stream().map(ConstraintViolation::getMessage).collect(Collectors.toSet());
	}

	@Test
	void datosCorrectosNoTienenErrores() {
		assertThat(validador.validate(request("Muzzarella", "9000.50", TipoProducto.PIZZA))).isEmpty();
	}

	@ParameterizedTest
	@ValueSource(strings = { "", "   " })
	void nombreVacioOEnBlanco(String nombre) {
		assertThat(mensajes(request(nombre, "10", TipoProducto.PIZZA))).containsExactly("El nombre es obligatorio");
	}

	@Test
	void nombreNulo() {
		assertThat(mensajes(request(null, "10", TipoProducto.PIZZA))).containsExactly("El nombre es obligatorio");
	}

	@Test
	void nombreDe100CaracteresEsValidoYDe101No() {
		assertThat(validador.validate(request("a".repeat(100), "10", TipoProducto.PIZZA))).isEmpty();
		assertThat(mensajes(request("a".repeat(101), "10", TipoProducto.PIZZA)))
				.containsExactly("El nombre no puede superar los 100 caracteres");
	}

	@Test
	void precioNulo() {
		assertThat(mensajes(request("x", null, TipoProducto.PIZZA))).containsExactly("El precio es obligatorio");
	}

	@ParameterizedTest
	@ValueSource(strings = { "0", "-1", "-0.01" })
	void precioCeroONegativo(String precio) {
		assertThat(mensajes(request("x", precio, TipoProducto.PIZZA))).containsExactly("El precio debe ser mayor a cero");
	}

	@Test
	void precioConMasDeDosDecimales() {
		assertThat(mensajes(request("x", "10.999", TipoProducto.PIZZA))).containsExactly("El precio admite hasta 2 decimales");
		assertThat(validador.validate(request("x", "10.99", TipoProducto.PIZZA))).isEmpty();
	}

	@Test
	void precioConMasDeDiezEnteros() {
		assertThat(validador.validate(request("x", "9999999999", TipoProducto.PIZZA))).isEmpty();
		assertThat(mensajes(request("x", "10000000000", TipoProducto.PIZZA)))
				.containsExactly("El precio admite hasta 2 decimales");
	}

	@Test
	void tipoNulo() {
		assertThat(mensajes(request("x", "10", null))).containsExactly("El tipo es obligatorio");
	}

	@Test
	void todosLosCamposVaciosDanTresErrores() {
		assertThat(mensajes(request(null, null, null)))
				.containsExactlyInAnyOrder("El nombre es obligatorio", "El precio es obligatorio", "El tipo es obligatorio");
	}

}
