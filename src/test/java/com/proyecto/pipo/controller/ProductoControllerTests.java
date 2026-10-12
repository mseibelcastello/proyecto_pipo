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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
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
				.andExpect(jsonPath("$.length()").value(4))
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
				.andExpect(jsonPath("$.length()").value(3));

		mockMvc.perform(delete("/api/productos/1")).andExpect(status().isNotFound());
	}

}
