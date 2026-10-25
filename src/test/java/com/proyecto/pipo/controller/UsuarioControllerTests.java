package com.proyecto.pipo.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.stream.IntStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.proyecto.pipo.model.EstadoUsuario;
import com.proyecto.pipo.model.Rol;
import com.proyecto.pipo.model.Usuario;
import com.proyecto.pipo.repository.UsuarioRepository;
import com.proyecto.pipo.security.TokensDePrueba;

import jakarta.servlet.http.Cookie;

// Registro, aceptación y administración de usuarios con la seguridad real (perfil "seguridad", ver
// AuthControllerTests). Cada test parte de la tabla de usuarios vacía y deja lo que crea: tiene su propia base.
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("seguridad")
@TestPropertySource(properties = {
		"pipo.jwt.secret=" + UsuarioControllerTests.SECRETO,
		"spring.datasource.url=jdbc:sqlite:target/test-usuarios.db" })
class UsuarioControllerTests {

	static final String SECRETO = "secreto-de-integracion-de-al-menos-32-caracteres";
	private static final String COOKIE = "pipo_token";
	private static final String CLAVE = "clave-segura-1";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UsuarioRepository repository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@BeforeEach
	void tablaLimpia() {
		repository.deleteAll();
		crear("ana", Rol.ADMIN, EstadoUsuario.ACTIVO);
		crear("beto", Rol.USUARIO, EstadoUsuario.ACTIVO);
	}

	private Usuario crear(String username, Rol rol, EstadoUsuario estado) {
		return repository.save(new Usuario(null, username, passwordEncoder.encode(CLAVE), rol, estado));
	}

	private Cookie sesionDe(String username) throws Exception {
		MvcResult resultado = mockMvc.perform(post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"username\":\"" + username + "\",\"password\":\"" + CLAVE + "\"}"))
				.andReturn();
		assertThat(resultado.getResponse().getStatus()).isEqualTo(200);
		return resultado.getResponse().getCookie(COOKIE);
	}

	private Long id(String username) {
		return repository.findByUsername(username).orElseThrow().getId();
	}

	private static String registro(String username, String password) {
		return "{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}";
	}

	private static String rol(String rol) {
		return "{\"rol\":\"" + rol + "\"}";
	}

	// --- Registro ---

	@Test
	void cualquieraPuedeRegistrarseSinSesionYQuedaPendiente() throws Exception {
		mockMvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON)
				.content(registro("Nuevo.Usuario", CLAVE)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.username").value("nuevo.usuario"))
				.andExpect(jsonPath("$.rol").value("USUARIO"));

		Usuario nuevo = repository.findByUsername("nuevo.usuario").orElseThrow();
		assertThat(nuevo.getEstado()).isEqualTo(EstadoUsuario.PENDIENTE);
		assertThat(nuevo.getRol()).isEqualTo(Rol.USUARIO);
		assertThat(nuevo.getPasswordHash()).isNotEqualTo(CLAVE);
	}

	@Test
	void elRegistroNoPermiteElegirElRolNiElEstado() throws Exception {
		mockMvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON)
				.content("{\"username\":\"intruso\",\"password\":\"" + CLAVE + "\",\"rol\":\"ADMIN\",\"estado\":\"ACTIVO\"}"))
				.andExpect(status().isCreated());

		Usuario intruso = repository.findByUsername("intruso").orElseThrow();
		assertThat(intruso.getRol()).isEqualTo(Rol.USUARIO);
		assertThat(intruso.getEstado()).isEqualTo(EstadoUsuario.PENDIENTE);
	}

	@Test
	void elRegistroRechazaUnNombreYaUsado() throws Exception {
		mockMvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON)
				.content(registro("ANA", CLAVE)))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.username").value("Ese nombre de usuario ya está en uso"));
	}

	@Test
	void elRegistroValidaLosDatos() throws Exception {
		mockMvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON)
				.content(registro("ab", "corta")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.username").exists())
				.andExpect(jsonPath("$.password").exists());
		mockMvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON)
				.content(registro("con espacios", CLAVE)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.username").exists());
		assertThat(repository.count()).isEqualTo(2);
	}

	@Test
	void elRegistroSeFrenaConDemasiadasSolicitudesPendientes() throws Exception {
		IntStream.range(0, 50).forEach(i -> crear("pendiente" + i, Rol.USUARIO, EstadoUsuario.PENDIENTE));

		mockMvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON)
				.content(registro("uno-mas", CLAVE)))
				.andExpect(status().isTooManyRequests());
	}

	@Test
	void unaCuentaPendienteNoPuedeIniciarSesion() throws Exception {
		crear("pendiente", Rol.USUARIO, EstadoUsuario.PENDIENTE);

		mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content(registro("pendiente", CLAVE)))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.general").value("Tu cuenta todavía no fue aceptada por un administrador"));
	}

	@Test
	void unaCuentaPendienteConContraseniaIncorrectaRecibeElErrorGenerico() throws Exception {
		crear("pendiente", Rol.USUARIO, EstadoUsuario.PENDIENTE);

		mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content(registro("pendiente", "otra-clave-9")))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.general").value("Usuario o contraseña incorrectos"));
	}

	// --- Solo ADMIN ---

	@Test
	void sinSesionLaAdministracionDaNoAutenticado() throws Exception {
		mockMvc.perform(get("/api/usuarios")).andExpect(status().isUnauthorized());
		mockMvc.perform(delete("/api/usuarios/1")).andExpect(status().isUnauthorized());
	}

	@Test
	void unUsuarioNormalNoPuedeAdministrarUsuarios() throws Exception {
		Cookie beto = sesionDe("beto");
		Long idAna = id("ana");

		mockMvc.perform(get("/api/usuarios").cookie(beto)).andExpect(status().isForbidden());
		mockMvc.perform(post("/api/usuarios/" + idAna + "/aceptar").cookie(beto)
				.contentType(MediaType.APPLICATION_JSON).content(rol("ADMIN")))
				.andExpect(status().isForbidden());
		mockMvc.perform(put("/api/usuarios/" + id("beto") + "/rol").cookie(beto)
				.contentType(MediaType.APPLICATION_JSON).content(rol("ADMIN")))
				.andExpect(status().isForbidden());
		mockMvc.perform(delete("/api/usuarios/" + idAna).cookie(beto)).andExpect(status().isForbidden());

		assertThat(repository.findByUsername("beto").orElseThrow().getRol()).isEqualTo(Rol.USUARIO);
		assertThat(repository.findByUsername("ana")).isPresent();
	}

	@Test
	void unUsuarioNormalSiPuedeUsarProductosYStock() throws Exception {
		Cookie beto = sesionDe("beto");

		mockMvc.perform(get("/api/productos").cookie(beto)).andExpect(status().isOk());
		mockMvc.perform(get("/api/stock").cookie(beto)).andExpect(status().isOk());
	}

	// --- Administración ---

	@Test
	void elAdminListaConLosPendientesPrimeroYSinDatosSensibles() throws Exception {
		crear("nuevo", Rol.USUARIO, EstadoUsuario.PENDIENTE);

		MvcResult resultado = mockMvc.perform(get("/api/usuarios").cookie(sesionDe("ana")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].username").value("nuevo"))
				.andExpect(jsonPath("$[0].estado").value("PENDIENTE"))
				.andExpect(jsonPath("$[1].username").value("ana"))
				.andReturn();

		assertThat(resultado.getResponse().getContentAsString()).doesNotContain("password").doesNotContain("Hash");
	}

	@Test
	void elAdminAceptaUnaSolicitudYElUsuarioYaPuedeEntrar() throws Exception {
		Usuario nuevo = crear("nuevo", Rol.USUARIO, EstadoUsuario.PENDIENTE);

		mockMvc.perform(post("/api/usuarios/" + nuevo.getId() + "/aceptar").cookie(sesionDe("ana"))
				.contentType(MediaType.APPLICATION_JSON).content(rol("ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.estado").value("ACTIVO"))
				.andExpect(jsonPath("$.rol").value("ADMIN"));

		mockMvc.perform(get("/api/usuarios").cookie(sesionDe("nuevo"))).andExpect(status().isOk());
	}

	@Test
	void elAdminRechazaUnaSolicitudEliminandola() throws Exception {
		Usuario nuevo = crear("nuevo", Rol.USUARIO, EstadoUsuario.PENDIENTE);

		mockMvc.perform(delete("/api/usuarios/" + nuevo.getId()).cookie(sesionDe("ana")))
				.andExpect(status().isNoContent());

		assertThat(repository.findByUsername("nuevo")).isEmpty();
	}

	@Test
	void elCambioDeRolValeEnElActoSinVolverAEntrar() throws Exception {
		Cookie ana = sesionDe("ana");
		Cookie beto = sesionDe("beto");
		mockMvc.perform(get("/api/usuarios").cookie(beto)).andExpect(status().isForbidden());

		mockMvc.perform(put("/api/usuarios/" + id("beto") + "/rol").cookie(ana)
				.contentType(MediaType.APPLICATION_JSON).content(rol("ADMIN")))
				.andExpect(status().isOk());

		// Beto sigue con la misma cookie, pero ya es administrador.
		mockMvc.perform(get("/api/usuarios").cookie(beto)).andExpect(status().isOk());
		mockMvc.perform(get("/api/auth/me").cookie(beto)).andExpect(jsonPath("$.rol").value("ADMIN"));
	}

	@Test
	void unUsuarioEliminadoPierdeElAccesoAunConSuCookie() throws Exception {
		Cookie ana = sesionDe("ana");
		Cookie beto = sesionDe("beto");
		mockMvc.perform(get("/api/productos").cookie(beto)).andExpect(status().isOk());

		mockMvc.perform(delete("/api/usuarios/" + id("beto")).cookie(ana)).andExpect(status().isNoContent());

		mockMvc.perform(get("/api/productos").cookie(beto)).andExpect(status().isUnauthorized());
	}

	@Test
	void unaCookieDeUnUsuarioQueNuncaExistioNoSirve() throws Exception {
		String token = TokensDePrueba.firmar(SECRETO, "pipo", "fantasma", "ADMIN",
				java.time.Instant.now(), java.time.Instant.now().plusSeconds(3600));

		mockMvc.perform(get("/api/usuarios").cookie(new Cookie(COOKIE, token))).andExpect(status().isUnauthorized());
	}

	@Test
	void elAdminNoPuedeEliminarseNiCambiarseElRol() throws Exception {
		Cookie ana = sesionDe("ana");

		mockMvc.perform(delete("/api/usuarios/" + id("ana")).cookie(ana))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.general").value("No podés eliminar tu propio usuario"));
		mockMvc.perform(put("/api/usuarios/" + id("ana") + "/rol").cookie(ana)
				.contentType(MediaType.APPLICATION_JSON).content(rol("USUARIO")))
				.andExpect(status().isConflict());

		assertThat(repository.findByUsername("ana").orElseThrow().getRol()).isEqualTo(Rol.ADMIN);
	}

	@Test
	void validaElRolYElIdDeLasAcciones() throws Exception {
		Cookie ana = sesionDe("ana");

		mockMvc.perform(put("/api/usuarios/" + id("beto") + "/rol").cookie(ana)
				.contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.rol").exists());
		mockMvc.perform(put("/api/usuarios/" + id("beto") + "/rol").cookie(ana)
				.contentType(MediaType.APPLICATION_JSON).content(rol("DUENIO")))
				.andExpect(status().isBadRequest());
		mockMvc.perform(delete("/api/usuarios/99999").cookie(ana)).andExpect(status().isNotFound());
	}

}
