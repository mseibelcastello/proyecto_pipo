package com.proyecto.pipo.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import com.proyecto.pipo.model.Producto;
import com.proyecto.pipo.model.TipoProducto;
import com.proyecto.pipo.repository.ProductoRepository;

// @Transactional: cada test deshace sus cambios en la base al terminar.
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ProductoControllerTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ProductoRepository repository;

	// En el perfil "test" no se cargan datos de ejemplo: cada test parte de estos dos productos.
	@BeforeEach
	void datosDePrueba() {
		repository.saveAll(List.of(
				new Producto(null, "Muzzarella", new BigDecimal("9000"), TipoProducto.PIZZA),
				new Producto(null, "Empanada de carne", new BigDecimal("1800"), TipoProducto.EMPANADA)));
	}

	@Test
	void listaLosProductos() throws Exception {
		mockMvc.perform(get("/api/productos"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[0].nombre").value("Muzzarella"))
				.andExpect(jsonPath("$[0].tipo").value("PIZZA"));
	}

	@Test
	void creaUnProducto() throws Exception {
		mockMvc.perform(post("/api/productos")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"nombre\":\"  Fugazzeta \",\"precio\":9500.50,\"tipo\":\"PIZZA\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.nombre").value("Fugazzeta"))
				.andExpect(jsonPath("$.precio").value(9500.50));

		mockMvc.perform(get("/api/productos"))
				.andExpect(jsonPath("$.length()").value(3));
	}

	@Test
	void rechazaDatosInvalidos() throws Exception {
		mockMvc.perform(post("/api/productos")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"nombre\":\"  \",\"precio\":-5}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.nombre").value("El nombre es obligatorio"))
				.andExpect(jsonPath("$.precio").value("El precio debe ser mayor a cero"))
				.andExpect(jsonPath("$.tipo").value("El tipo es obligatorio"));

		mockMvc.perform(get("/api/productos"))
				.andExpect(jsonPath("$.length()").value(2));
	}

	@Test
	void rechazaTipoInexistenteYJsonMalFormado() throws Exception {
		mockMvc.perform(post("/api/productos")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"nombre\":\"x\",\"precio\":1,\"tipo\":\"PASTA\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.general").exists());

		mockMvc.perform(post("/api/productos")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{esto no es json"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.general").exists());
	}

	@Test
	void actualizaUnProducto() throws Exception {
		mockMvc.perform(put("/api/productos/1")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"nombre\":\"Muzzarella especial\",\"precio\":9900,\"tipo\":\"PIZZA\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(1))
				.andExpect(jsonPath("$.nombre").value("Muzzarella especial"))
				.andExpect(jsonPath("$.precio").value(9900));

		mockMvc.perform(get("/api/productos"))
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[0].nombre").value("Muzzarella especial"));
	}

	@Test
	void noActualizaConDatosInvalidosNiSiNoExiste() throws Exception {
		mockMvc.perform(put("/api/productos/1")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"nombre\":\"\",\"precio\":0,\"tipo\":\"PIZZA\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.nombre").value("El nombre es obligatorio"));

		mockMvc.perform(put("/api/productos/9999")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"nombre\":\"x\",\"precio\":1,\"tipo\":\"PIZZA\"}"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.general").exists());
	}

	@Test
	void eliminaUnProducto() throws Exception {
		mockMvc.perform(delete("/api/productos/1")).andExpect(status().isNoContent());

		mockMvc.perform(get("/api/productos"))
				.andExpect(jsonPath("$.length()").value(1));

		mockMvc.perform(delete("/api/productos/1")).andExpect(status().isNotFound());
	}

	// ---- Límites de validación de POST /api/productos ----

	private ResultActions postProducto(String nombre, String precio, String tipo) throws Exception {
		return mockMvc.perform(post("/api/productos")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"nombre\":\"" + nombre + "\",\"precio\":" + precio + ",\"tipo\":\"" + tipo + "\"}"));
	}

	@Test
	void aceptaUnNombreDe100Caracteres() throws Exception {
		postProducto("a".repeat(100), "1000", "PIZZA")
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.nombre").value("a".repeat(100)));
	}

	@Test
	void rechazaUnNombreDe101Caracteres() throws Exception {
		postProducto("a".repeat(101), "1000", "PIZZA")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.nombre").value("El nombre no puede superar los 100 caracteres"));
	}

	@Test
	void aceptaUnPrecioConDosDecimales() throws Exception {
		postProducto("Fugazzeta", "10.25", "PIZZA")
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.precio").value(10.25));
	}

	@Test
	void rechazaUnPrecioConTresDecimales() throws Exception {
		postProducto("Fugazzeta", "10.255", "PIZZA")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.precio").value("El precio admite hasta 2 decimales"));
	}

	@Test
	void rechazaUnPrecioEnCero() throws Exception {
		postProducto("Fugazzeta", "0", "PIZZA")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.precio").value("El precio debe ser mayor a cero"));
	}

	@Test
	void aceptaElPrecioMinimoPositivo() throws Exception {
		postProducto("Fugazzeta", "0.01", "PIZZA")
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.precio").value(0.01));
	}

	@ParameterizedTest
	@ValueSource(strings = { "PIZZA", "EMPANADA" })
	void aceptaLosDosTiposValidos(String tipo) throws Exception {
		postProducto("Producto", "1000", tipo)
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.tipo").value(tipo));
	}

	// El tipo distingue mayúsculas: "pizza" tampoco es válido.
	@ParameterizedTest
	@ValueSource(strings = { "PASTA", "pizza" })
	void rechazaTiposInvalidos(String tipo) throws Exception {
		postProducto("Producto", "1000", tipo)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.general").exists());
	}

}
