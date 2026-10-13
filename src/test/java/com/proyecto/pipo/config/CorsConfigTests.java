package com.proyecto.pipo.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class CorsConfigTests {

	private static final String ORIGEN_PERMITIDO = "http://localhost:3000";

	@Autowired
	private MockMvc mockMvc;

	@Test
	void permiteElOrigenDelFront() throws Exception {
		mockMvc.perform(get("/api/ping").header(HttpHeaders.ORIGIN, ORIGEN_PERMITIDO))
				.andExpect(status().isOk())
				.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, ORIGEN_PERMITIDO));
	}

	@Test
	void respondeLaPeticionPreviaDeUnPut() throws Exception {
		mockMvc.perform(options("/api/productos/1")
				.header(HttpHeaders.ORIGIN, ORIGEN_PERMITIDO)
				.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "PUT"))
				.andExpect(status().isOk())
				.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, ORIGEN_PERMITIDO));
	}

	@Test
	void rechazaOtrosOrigenes() throws Exception {
		mockMvc.perform(get("/api/ping").header(HttpHeaders.ORIGIN, "http://sitio-malo.com"))
				.andExpect(status().isForbidden());
	}

}
