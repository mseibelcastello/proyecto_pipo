package com.proyecto.pipo.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.proyecto.pipo.model.Producto;
import com.proyecto.pipo.model.StockDiario;
import com.proyecto.pipo.model.TipoProducto;
import com.proyecto.pipo.repository.ProductoRepository;
import com.proyecto.pipo.repository.StockDiarioRepository;
import com.proyecto.pipo.service.StockService;

// @Transactional: cada test deshace sus cambios en la base al terminar.
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class StockControllerTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ProductoRepository productoRepository;

	@Autowired
	private StockDiarioRepository stockRepository;

	@Autowired
	private StockService stockService;

	private Producto muzzarella;
	private Producto carne;

	// En el perfil "test" no se cargan datos de ejemplo: cada test parte de estos dos productos.
	@BeforeEach
	void datosDePrueba() {
		muzzarella = productoRepository
				.save(new Producto(null, "Muzzarella", new BigDecimal("9000"), TipoProducto.PIZZA));
		carne = productoRepository
				.save(new Producto(null, "Empanada de carne", new BigDecimal("1800"), TipoProducto.EMPANADA));
	}

	private String cuerpo(Long productoId, String cantidad) {
		return "{\"items\":[{\"productoId\":" + productoId + ",\"cantidad\":" + cantidad + "}]}";
	}

	@Test
	void listaTodosLosProductosConCeroSiNoSeCargoStock() throws Exception {
		mockMvc.perform(get("/api/stock"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[0].nombre").value("Muzzarella"))
				.andExpect(jsonPath("$[0].cantidadInicial").value(0))
				.andExpect(jsonPath("$[0].cantidadDisponible").value(0));
	}

	@Test
	void cargaElStockDeHoy() throws Exception {
		mockMvc.perform(put("/api/stock")
				.contentType(MediaType.APPLICATION_JSON)
				.content(cuerpo(muzzarella.getId(), "20")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].cantidadInicial").value(20))
				.andExpect(jsonPath("$[0].cantidadDisponible").value(20))
				.andExpect(jsonPath("$[0].fecha").value(LocalDate.now().toString()))
				.andExpect(jsonPath("$[1].cantidadInicial").value(0));

		mockMvc.perform(get("/api/stock"))
				.andExpect(jsonPath("$[0].cantidadDisponible").value(20));
	}

	@Test
	void recargarElStockConservaLoVendido() throws Exception {
		mockMvc.perform(put("/api/stock")
				.contentType(MediaType.APPLICATION_JSON)
				.content(cuerpo(muzzarella.getId(), "20")));
		stockService.descontar(muzzarella.getId(), LocalDate.now(), 5);

		mockMvc.perform(put("/api/stock")
				.contentType(MediaType.APPLICATION_JSON)
				.content(cuerpo(muzzarella.getId(), "30")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].cantidadInicial").value(30))
				.andExpect(jsonPath("$[0].cantidadDisponible").value(25));
	}

	@Test
	void rechazaUnaCantidadMenorALoVendido() throws Exception {
		mockMvc.perform(put("/api/stock")
				.contentType(MediaType.APPLICATION_JSON)
				.content(cuerpo(muzzarella.getId(), "20")));
		stockService.descontar(muzzarella.getId(), LocalDate.now(), 15);

		mockMvc.perform(put("/api/stock")
				.contentType(MediaType.APPLICATION_JSON)
				.content(cuerpo(muzzarella.getId(), "10")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.general").exists());
	}

	@ParameterizedTest
	@ValueSource(strings = { "-1", "10001", "null" })
	void rechazaCantidadesInvalidas(String cantidad) throws Exception {
		mockMvc.perform(put("/api/stock")
				.contentType(MediaType.APPLICATION_JSON)
				.content(cuerpo(muzzarella.getId(), cantidad)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$['items[0].cantidad']").exists());
	}

	@Test
	void rechazaUnaListaFaltante() throws Exception {
		mockMvc.perform(put("/api/stock")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.items").value("La lista de stock es obligatoria"));
	}

	@Test
	void devuelve404SiElProductoNoExiste() throws Exception {
		mockMvc.perform(put("/api/stock")
				.contentType(MediaType.APPLICATION_JSON)
				.content(cuerpo(9999L, "5")))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.general").value("No existe el producto 9999"));
	}

	@Test
	void copiaElStockDelDiaAnterior() throws Exception {
		stockRepository.save(new StockDiario(null, muzzarella, LocalDate.now().minusDays(1), 12, 3));

		mockMvc.perform(post("/api/stock/copiar-ayer"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].cantidadInicial").value(12))
				.andExpect(jsonPath("$[0].cantidadDisponible").value(12));
	}

	@Test
	void copiarAyerDa404SiNuncaSeCargoStock() throws Exception {
		mockMvc.perform(post("/api/stock/copiar-ayer"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.general").value("No hay stock de días anteriores para copiar"));
	}

}
