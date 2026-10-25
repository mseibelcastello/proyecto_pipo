package com.proyecto.pipo.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.proyecto.pipo.model.EstadoUsuario;
import com.proyecto.pipo.model.Rol;
import com.proyecto.pipo.model.Usuario;
import com.proyecto.pipo.repository.TokenUsuarioRepository;
import com.proyecto.pipo.repository.UsuarioRepository;

// El límite de intentos de login por dirección IP (activado para estos tests: en la aplicación viene apagado), con la
// seguridad real y límites chicos (3 por IP) para poder probarlo. Tiene su propio contexto y su propia base. Cada test usa direcciones propias: el contador vive en memoria
// y se comparte entre los tests de esta clase.
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("seguridad")
@TestPropertySource(properties = {
		"pipo.jwt.secret=secreto-de-integracion-de-al-menos-32-caracteres",
		"pipo.login.limite-por-ip=true",
		"pipo.login.max-fallos-ip=3",
		"pipo.login.max-fallos-usuario=5",
		"spring.datasource.url=jdbc:sqlite:target/test-limite-login.db" })
class LimiteDeLoginControllerTests {

	private static final String CLAVE = "clave-segura-1";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UsuarioRepository repository;

	@Autowired
	private TokenUsuarioRepository tokens;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@BeforeEach
	void usuarios() {
		tokens.deleteAll();
		repository.deleteAll();
		for (String nombre : new String[] { "ana", "beto", "carla", "dani" }) {
			repository.save(new Usuario(null, nombre, passwordEncoder.encode(CLAVE), Rol.USUARIO, EstadoUsuario.ACTIVO));
		}
	}

	private static RequestPostProcessor desde(String ip) {
		return request -> {
			request.setRemoteAddr(ip);
			return request;
		};
	}

	private MvcResult login(String usuario, String clave, String ip) throws Exception {
		return mockMvc.perform(post("/api/auth/login")
				.with(desde(ip))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"username\":\"" + usuario + "\",\"password\":\"" + clave + "\"}"))
				.andReturn();
	}

	@Test
	void tresFallosDesdeUnaDireccionLaBloqueanAunqueSeanUsuariosDistintos() throws Exception {
		// Un intento contra cada cuenta: el límite por usuario no ve nada raro, el de dirección sí.
		assertThat(login("ana", "mal-1234", "203.0.113.10").getResponse().getStatus()).isEqualTo(401);
		assertThat(login("beto", "mal-1234", "203.0.113.10").getResponse().getStatus()).isEqualTo(401);
		assertThat(login("carla", "mal-1234", "203.0.113.10").getResponse().getStatus()).isEqualTo(401);

		mockMvc.perform(post("/api/auth/login")
				.with(desde("203.0.113.10"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"username\":\"dani\",\"password\":\"" + CLAVE + "\"}"))
				.andExpect(status().isTooManyRequests())
				.andExpect(header().exists(HttpHeaders.RETRY_AFTER))
				.andExpect(jsonPath("$.general").value(org.hamcrest.Matchers.containsString("Demasiados intentos")))
				.andExpect(cookie().doesNotExist("pipo_token"));
	}

	@Test
	void otraDireccionSigueEntrandoNormalmente() throws Exception {
		for (int i = 0; i < 3; i++) {
			login("ana", "mal-1234", "203.0.113.20");
		}

		assertThat(login("ana", CLAVE, "203.0.113.20").getResponse().getStatus()).isEqualTo(429);
		assertThat(login("beto", CLAVE, "198.51.100.77").getResponse().getStatus()).isEqualTo(200);
	}

	@Test
	void conMenosFallosQueElLimiteNoSeBloquea() throws Exception {
		login("ana", "mal-1234", "203.0.113.30");
		login("ana", "mal-1234", "203.0.113.30");

		assertThat(login("ana", CLAVE, "203.0.113.30").getResponse().getStatus()).isEqualTo(200);
	}

	@Test
	void elBloqueoPorDireccionRespondeIgualQueElDeUsuarioParaNoDarPistas() throws Exception {
		for (int i = 0; i < 3; i++) {
			login("carla", "mal-1234", "203.0.113.40");
		}

		MvcResult porDireccion = login("dani", CLAVE, "203.0.113.40");

		assertThat(porDireccion.getResponse().getStatus()).isEqualTo(429);
		assertThat(porDireccion.getResponse().getContentAsString()).doesNotContain("dirección").doesNotContain("IP");
	}

}
