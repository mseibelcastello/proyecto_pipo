package com.proyecto.pipo.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

class LoginRequestTests {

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

	private LoginRequest request(String username, String password) {
		LoginRequest datos = new LoginRequest();
		datos.setUsername(username);
		datos.setPassword(password);
		return datos;
	}

	// Campo -> mensaje de error, como lo recibe el front en un 400.
	private Map<String, String> errores(LoginRequest datos) {
		Set<ConstraintViolation<LoginRequest>> violaciones = validador.validate(datos);
		return violaciones.stream().collect(Collectors.toMap(v -> v.getPropertyPath().toString(),
				ConstraintViolation::getMessage));
	}

	@Test
	void aceptaUsuarioYContraseniaValidos() {
		assertThat(errores(request("ana", "clave-segura-1"))).isEmpty();
	}

	@ParameterizedTest
	@ValueSource(strings = { "", " ", "   " })
	void rechazaUnUsuarioVacioOEnBlanco(String username) {
		assertThat(errores(request(username, "clave-segura-1")))
				.containsEntry("username", "El usuario es obligatorio");
	}

	@Test
	void rechazaUnUsuarioNulo() {
		assertThat(errores(request(null, "clave-segura-1"))).containsKey("username");
	}

	@Test
	void rechazaUnUsuarioDeMasDeCincuentaCaracteres() {
		assertThat(errores(request("a".repeat(51), "clave-segura-1")))
				.containsEntry("username", "El usuario no puede superar los 50 caracteres");
		assertThat(errores(request("a".repeat(50), "clave-segura-1"))).isEmpty();
	}

	@ParameterizedTest
	@ValueSource(strings = { "", " ", "   " })
	void rechazaUnaContraseniaVaciaOEnBlanco(String password) {
		assertThat(errores(request("ana", password))).containsEntry("password", "La contraseña es obligatoria");
	}

	@Test
	void rechazaUnaContraseniaNula() {
		assertThat(errores(request("ana", null))).containsKey("password");
	}

	@Test
	void rechazaUnaContraseniaDeMasDeSetentaYDosCaracteres() {
		assertThat(errores(request("ana", "a".repeat(73))))
				.containsEntry("password", "La contraseña no puede superar los 72 caracteres");
		assertThat(errores(request("ana", "a".repeat(72)))).isEmpty();
	}

	@Test
	void informaLosDosCamposALaVez() {
		assertThat(errores(request("", ""))).containsOnlyKeys("username", "password");
	}

	@Test
	void laContraseniaNoApareceEnElToString() {
		assertThat(request("ana", "clave-super-secreta").toString())
				.contains("ana")
				.doesNotContain("clave-super-secreta");
	}

}
