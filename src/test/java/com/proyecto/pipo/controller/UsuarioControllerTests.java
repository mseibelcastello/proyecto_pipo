package com.proyecto.pipo.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.stream.IntStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.proyecto.pipo.mail.CorreoEspia;
import com.proyecto.pipo.model.EstadoUsuario;
import com.proyecto.pipo.model.Rol;
import com.proyecto.pipo.model.Usuario;
import com.proyecto.pipo.repository.TokenUsuarioRepository;
import com.proyecto.pipo.repository.UsuarioRepository;
import com.proyecto.pipo.security.TokensDePrueba;

import jakarta.servlet.http.Cookie;

// Registro, aceptación y administración de usuarios con la seguridad real (perfil "seguridad", ver
// AuthControllerTests). Cada test parte de la tabla de usuarios vacía y deja lo que crea: tiene su propia base.
@SpringBootTest
@AutoConfigureMockMvc
@Import(CorreoEspia.class)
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
	private TokenUsuarioRepository tokens;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private CorreoEspia.Espia correo;

	@BeforeEach
	void tablaLimpia() {
		tokens.deleteAll();
		repository.deleteAll();
		correo.enviados.clear();
		correo.fallar = false;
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

	private static String credenciales(String username, String password) {
		return "{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}";
	}

	private static String registro(String username, String email, String password) {
		return "{\"username\":\"" + username + "\",\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
	}

	private static String rol(String rol) {
		return "{\"rol\":\"" + rol + "\"}";
	}

	// --- Registro y confirmación del mail ---

	private void registrar(String username, String email) throws Exception {
		mockMvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON)
				.content(registro(username, email, CLAVE)))
				.andExpect(status().isCreated());
	}

	private void confirmarMail(String token) throws Exception {
		mockMvc.perform(post("/api/auth/verificar-mail").contentType(MediaType.APPLICATION_JSON)
				.content("{\"token\":\"" + token + "\"}"))
				.andExpect(status().isNoContent());
	}

	@Test
	void cualquieraPuedeRegistrarseSinSesionYQuedaSinVerificarConUnMailEnCamino() throws Exception {
		mockMvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON)
				.content(registro("Nuevo.Usuario", "Nuevo@Ejemplo.com", CLAVE)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.username").value("nuevo.usuario"))
				.andExpect(jsonPath("$.rol").value("USUARIO"));

		Usuario nuevo = repository.findByUsername("nuevo.usuario").orElseThrow();
		assertThat(nuevo.getEstado()).isEqualTo(EstadoUsuario.SIN_VERIFICAR);
		assertThat(nuevo.getRol()).isEqualTo(Rol.USUARIO);
		assertThat(nuevo.getEmail()).isEqualTo("nuevo@ejemplo.com");
		assertThat(nuevo.getPasswordHash()).isNotEqualTo(CLAVE);
		assertThat(correo.ultimo().para()).isEqualTo("nuevo@ejemplo.com");
		assertThat(correo.ultimo().texto()).contains("/verificar?token=").doesNotContain(CLAVE);
	}

	@Test
	void elRegistroNoPermiteElegirElRolNiElEstado() throws Exception {
		mockMvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON)
				.content("{\"username\":\"intruso\",\"email\":\"i@ejemplo.com\",\"password\":\"" + CLAVE
						+ "\",\"rol\":\"ADMIN\",\"estado\":\"ACTIVO\"}"))
				.andExpect(status().isCreated());

		Usuario intruso = repository.findByUsername("intruso").orElseThrow();
		assertThat(intruso.getRol()).isEqualTo(Rol.USUARIO);
		assertThat(intruso.getEstado()).isEqualTo(EstadoUsuario.SIN_VERIFICAR);
	}

	@Test
	void elRegistroRechazaUnNombreYaUsado() throws Exception {
		mockMvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON)
				.content(registro("ANA", "otro@ejemplo.com", CLAVE)))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.username").value("Ese nombre de usuario ya está en uso"));
		assertThat(correo.enviados).isEmpty();
	}

	@Test
	void elRegistroRechazaUnMailYaRegistrado() throws Exception {
		Usuario ana = repository.findByUsername("ana").orElseThrow();
		ana.setEmail("ana@ejemplo.com");
		repository.save(ana);

		mockMvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON)
				.content(registro("otra", "ANA@ejemplo.com", CLAVE)))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.email").value("Ese mail ya está registrado"));
	}

	@Test
	void elRegistroValidaLosDatos() throws Exception {
		mockMvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON)
				.content(registro("ab", "esto-no-es-un-mail", "corta")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.username").exists())
				.andExpect(jsonPath("$.email").exists())
				.andExpect(jsonPath("$.password").exists());
		mockMvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON)
				.content(registro("con espacios", "a@ejemplo.com", CLAVE)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.username").exists());
		mockMvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON)
				.content("{\"username\":\"sinmail\",\"password\":\"" + CLAVE + "\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.email").exists());
		assertThat(repository.count()).isEqualTo(2);
	}

	@Test
	void elRegistroSeFrenaConDemasiadasSolicitudesPendientes() throws Exception {
		IntStream.range(0, 50).forEach(i -> crear("pendiente" + i, Rol.USUARIO, EstadoUsuario.PENDIENTE));

		mockMvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON)
				.content(registro("uno-mas", "uno@ejemplo.com", CLAVE)))
				.andExpect(status().isTooManyRequests());
	}

	@Test
	void siElMailFallaEnSegundoPlanoLaCuentaSeDescartaYSePuedePedirDeNuevo() throws Exception {
		correo.fallar = true;

		// El envío va en segundo plano (en los tests, en el momento): el registro ya respondió bien.
		mockMvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON)
				.content(registro("nuevo", "nuevo@ejemplo.com", CLAVE)))
				.andExpect(status().isCreated());

		assertThat(repository.findByUsername("nuevo")).isEmpty();
	}

	@Test
	void unaCuentaSinVerificarNoPuedeIniciarSesion() throws Exception {
		registrar("nuevo", "nuevo@ejemplo.com");

		mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content(credenciales("nuevo", CLAVE)))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.general").value(org.hamcrest.Matchers.containsString("confirmaste tu mail")));
	}

	@Test
	void elAdminVeLosMailsEnviadosQueNoSeConfirmaronConLaFechaEnQueVenceElLink() throws Exception {
		registrar("nuevo", "nuevo@ejemplo.com");
		long antes = System.currentTimeMillis();

		MvcResult resultado = mockMvc.perform(get("/api/usuarios").cookie(sesionDe("ana")))
				.andExpect(jsonPath("$[?(@.username=='nuevo')].estado").value("SIN_VERIFICAR"))
				.andExpect(jsonPath("$[?(@.username=='nuevo')].email").value("nuevo@ejemplo.com"))
				.andReturn();

		// El link de confirmación dura 24 horas desde que se mandó el mail.
		String cuerpo = resultado.getResponse().getContentAsString();
		long vence = Long.parseLong(cuerpo.replaceAll(".*\"venceEn\":(\\d+).*", "$1"));
		assertThat(vence - antes).isBetween(23 * 3_600_000L, 25 * 3_600_000L);
	}

	@Test
	void confirmarElMailPasaLaSolicitudAEsperarLaAceptacionYYaNoTieneVencimiento() throws Exception {
		registrar("nuevo", "nuevo@ejemplo.com");
		Cookie ana = sesionDe("ana");

		confirmarMail(correo.ultimo().token());

		assertThat(repository.findByUsername("nuevo").orElseThrow().getEstado()).isEqualTo(EstadoUsuario.PENDIENTE);
		mockMvc.perform(get("/api/usuarios").cookie(ana))
				.andExpect(jsonPath("$[0].username").value("nuevo"))
				.andExpect(jsonPath("$[0].estado").value("PENDIENTE"))
				.andExpect(jsonPath("$[0].email").value("nuevo@ejemplo.com"))
				.andExpect(jsonPath("$[0].venceEn").value(org.hamcrest.Matchers.nullValue()));
	}

	@Test
	void elAdminPuedeDescartarUnMailSinConfirmar() throws Exception {
		registrar("nuevo", "nuevo@ejemplo.com");
		Long id = id("nuevo");

		mockMvc.perform(delete("/api/usuarios/" + id).cookie(sesionDe("ana"))).andExpect(status().isNoContent());

		assertThat(repository.findByUsername("nuevo")).isEmpty();
		assertThat(tokens.count()).isZero();
	}

	@Test
	void noSePuedeAceptarAQuienTodaviaNoConfirmoElMail() throws Exception {
		registrar("nuevo", "nuevo@ejemplo.com");

		mockMvc.perform(post("/api/usuarios/" + id("nuevo") + "/aceptar").cookie(sesionDe("ana"))
				.contentType(MediaType.APPLICATION_JSON).content(rol("USUARIO")))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.general").value("Esa persona todavía no confirmó su mail"));
	}

	@Test
	void despuesDeConfirmarElMailAunNoPuedeEntrarHastaQueLoAcepten() throws Exception {
		registrar("nuevo", "nuevo@ejemplo.com");
		confirmarMail(correo.ultimo().token());

		mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content(credenciales("nuevo", CLAVE)))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.general").value("Tu cuenta todavía no fue aceptada por un administrador"));
	}

	@Test
	void unLinkDeVerificacionSoloSirveUnaVez() throws Exception {
		registrar("nuevo", "nuevo@ejemplo.com");
		String token = correo.ultimo().token();
		confirmarMail(token);

		mockMvc.perform(post("/api/auth/verificar-mail").contentType(MediaType.APPLICATION_JSON)
				.content("{\"token\":\"" + token + "\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.general").value("El link no es válido o ya venció. Pedí uno nuevo"));
	}

	@Test
	void unCodigoInventadoNoVerificaNada() throws Exception {
		mockMvc.perform(post("/api/auth/verificar-mail").contentType(MediaType.APPLICATION_JSON)
				.content("{\"token\":\"inventado\"}"))
				.andExpect(status().isBadRequest());
		mockMvc.perform(post("/api/auth/verificar-mail").contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void unLinkVencidoNoVerificaLaCuenta() throws Exception {
		registrar("nuevo", "nuevo@ejemplo.com");
		tokens.findAll().forEach(token -> {
			token.setVenceEn(System.currentTimeMillis() - 1000);
			tokens.save(token);
		});

		mockMvc.perform(post("/api/auth/verificar-mail").contentType(MediaType.APPLICATION_JSON)
				.content("{\"token\":\"" + correo.ultimo().token() + "\"}"))
				.andExpect(status().isBadRequest());
		assertThat(repository.findByUsername("nuevo").orElseThrow().getEstado()).isEqualTo(EstadoUsuario.SIN_VERIFICAR);
	}

	@Test
	void quienNoRecibioElMailPuedeVolverAPedirLaCuenta() throws Exception {
		registrar("nuevo", "nuevo@ejemplo.com");
		String primero = correo.ultimo().token();

		registrar("nuevo", "nuevo@ejemplo.com");

		assertThat(correo.enviados).hasSize(2);
		assertThat(repository.findAll().stream().filter(u -> u.getUsername().equals("nuevo"))).hasSize(1);
		// El link anterior ya no sirve; el nuevo sí.
		mockMvc.perform(post("/api/auth/verificar-mail").contentType(MediaType.APPLICATION_JSON)
				.content("{\"token\":\"" + primero + "\"}"))
				.andExpect(status().isBadRequest());
		confirmarMail(correo.ultimo().token());
	}

	// --- Recuperar la contraseña y el usuario ---

	private void activo(String username, String email) {
		Usuario usuario = repository.findByUsername(username).orElseThrow();
		usuario.setEmail(email);
		repository.save(usuario);
	}

	@Test
	void olvideLaClaveRespondeLoMismoExistaONoElMail() throws Exception {
		activo("beto", "beto@ejemplo.com");

		mockMvc.perform(post("/api/auth/olvide-clave").contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"beto@ejemplo.com\"}")).andExpect(status().isAccepted()).andExpect(content().string(""));
		mockMvc.perform(post("/api/auth/olvide-clave").contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"nadie@ejemplo.com\"}")).andExpect(status().isAccepted()).andExpect(content().string(""));

		assertThat(correo.enviados).hasSize(1);
		assertThat(correo.ultimo().para()).isEqualTo("beto@ejemplo.com");
	}

	@Test
	void conElLinkDelMailSeElijeUnaContraseniaNuevaYLaViejaDejaDeServir() throws Exception {
		activo("beto", "beto@ejemplo.com");
		mockMvc.perform(post("/api/auth/olvide-clave").contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"beto@ejemplo.com\"}")).andExpect(status().isAccepted());

		mockMvc.perform(post("/api/auth/restablecer-clave").contentType(MediaType.APPLICATION_JSON)
				.content("{\"token\":\"" + correo.ultimo().token() + "\",\"password\":\"otra-clave-nueva-9\"}"))
				.andExpect(status().isNoContent());

		mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content(credenciales("beto", "otra-clave-nueva-9"))).andExpect(status().isOk());
		mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content(credenciales("beto", CLAVE))).andExpect(status().isUnauthorized());
	}

	@Test
	void unLinkDeRecuperacionSoloSirveUnaVez() throws Exception {
		activo("beto", "beto@ejemplo.com");
		mockMvc.perform(post("/api/auth/olvide-clave").contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"beto@ejemplo.com\"}"));
		String token = correo.ultimo().token();
		String cuerpo = "{\"token\":\"" + token + "\",\"password\":\"otra-clave-nueva-9\"}";

		mockMvc.perform(post("/api/auth/restablecer-clave").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
				.andExpect(status().isNoContent());
		mockMvc.perform(post("/api/auth/restablecer-clave").contentType(MediaType.APPLICATION_JSON).content(cuerpo))
				.andExpect(status().isBadRequest());
	}

	@Test
	void unLinkDeVerificacionNoSirveParaCambiarLaContrasenia() throws Exception {
		registrar("nuevo", "nuevo@ejemplo.com");

		mockMvc.perform(post("/api/auth/restablecer-clave").contentType(MediaType.APPLICATION_JSON)
				.content("{\"token\":\"" + correo.ultimo().token() + "\",\"password\":\"otra-clave-nueva-9\"}"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void laContraseniaNuevaTieneQueCumplirLasMismasReglas() throws Exception {
		mockMvc.perform(post("/api/auth/restablecer-clave").contentType(MediaType.APPLICATION_JSON)
				.content("{\"token\":\"x\",\"password\":\"corta\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.password").exists());
	}

	@Test
	void olvideElUsuarioMandaElNombreAlMail() throws Exception {
		activo("beto", "beto@ejemplo.com");

		mockMvc.perform(post("/api/auth/olvide-usuario").contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"BETO@ejemplo.com\"}")).andExpect(status().isAccepted());

		assertThat(correo.ultimo().para()).isEqualTo("beto@ejemplo.com");
		assertThat(correo.ultimo().texto()).contains("beto");
	}

	@Test
	void unaCuentaSinVerificarNoRecibeMailsDeRecuperacion() throws Exception {
		registrar("nuevo", "nuevo@ejemplo.com");
		int antes = correo.enviados.size();

		mockMvc.perform(post("/api/auth/olvide-clave").contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"nuevo@ejemplo.com\"}")).andExpect(status().isAccepted());

		assertThat(correo.enviados).hasSize(antes);
	}

	@Test
	void unMailConFormatoInvalidoSeRechazaEnLaRecuperacion() throws Exception {
		mockMvc.perform(post("/api/auth/olvide-clave").contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"no-es-un-mail\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.email").exists());
	}

	@Test
	void unaCuentaPendienteConContraseniaIncorrectaRecibeElErrorGenerico() throws Exception {
		crear("pendiente", Rol.USUARIO, EstadoUsuario.PENDIENTE);

		mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content(credenciales("pendiente", "otra-clave-9")))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.general").value("Usuario o contraseña incorrectos"));
	}

	@Test
	void unaCuentaPendienteNoPuedeIniciarSesion() throws Exception {
		crear("pendiente", Rol.USUARIO, EstadoUsuario.PENDIENTE);

		mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content(credenciales("pendiente", CLAVE)))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.general").value("Tu cuenta todavía no fue aceptada por un administrador"));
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
	void elCambioDeRolCierraLaSesionYAlVolverAEntrarYaEsAdministrador() throws Exception {
		Cookie ana = sesionDe("ana");
		Cookie beto = sesionDe("beto");
		mockMvc.perform(get("/api/usuarios").cookie(beto)).andExpect(status().isForbidden());

		mockMvc.perform(put("/api/usuarios/" + id("beto") + "/rol").cookie(ana)
				.contentType(MediaType.APPLICATION_JSON).content(rol("ADMIN")))
				.andExpect(status().isOk());

		// La cookie vieja ya no sirve; con una nueva, Beto es administrador.
		mockMvc.perform(get("/api/usuarios").cookie(beto)).andExpect(status().isUnauthorized());
		Cookie nueva = sesionDe("beto");
		mockMvc.perform(get("/api/usuarios").cookie(nueva)).andExpect(status().isOk());
		mockMvc.perform(get("/api/auth/me").cookie(nueva)).andExpect(jsonPath("$.rol").value("ADMIN"));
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
