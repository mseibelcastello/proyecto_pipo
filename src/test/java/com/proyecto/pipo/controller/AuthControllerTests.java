package com.proyecto.pipo.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import com.proyecto.pipo.model.EstadoUsuario;
import com.proyecto.pipo.model.Rol;
import com.proyecto.pipo.model.TipoToken;
import com.proyecto.pipo.model.Usuario;
import com.proyecto.pipo.repository.UsuarioRepository;
import com.proyecto.pipo.security.TokensDePrueba;
import com.proyecto.pipo.service.TokenUsuarioService;

import jakarta.servlet.http.Cookie;

// En el perfil "test" la seguridad está abierta para no complicar los demás tests. Este usa su propio
// perfil ("seguridad", distinto de "test"), así que corre con la seguridad real: cookie, JWT y rutas
// protegidas. Tiene su propia base para no pisar la de los otros tests.
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("seguridad")
@TestPropertySource(properties = {
		"pipo.jwt.secret=" + AuthControllerTests.SECRETO,
		"spring.datasource.url=jdbc:sqlite:target/test-seguridad.db" })
@Transactional
class AuthControllerTests {

	static final String SECRETO = "secreto-de-integracion-de-al-menos-32-caracteres";
	private static final String OTRO_SECRETO = "otro-secreto-distinto-de-integracion-32-caracteres";
	private static final String COOKIE = "pipo_token";
	private static final String CLAVE = "clave-segura-1";
	private static final String ORIGEN_PERMITIDO = "http://localhost:3000";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UsuarioRepository repository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private TokenUsuarioService tokens;

	// El bloqueo por intentos fallidos vive en memoria y se comparte entre tests: por eso los tests que
	// fallan logins usan usuarios distintos, así uno no bloquea a otro.
	@BeforeEach
	void crearUsuarios() {
		crearUsuario("ana", Rol.USUARIO);
	}

	private void crearUsuario(String username, Rol rol) {
		repository.save(new Usuario(null, username, passwordEncoder.encode(CLAVE), rol, EstadoUsuario.ACTIVO));
	}

	private MvcResult login(String username, String password) throws Exception {
		return mockMvc.perform(post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
				.andReturn();
	}

	private Cookie sesionDe(String username) throws Exception {
		MvcResult resultado = login(username, CLAVE);
		assertThat(resultado.getResponse().getStatus()).isEqualTo(200);
		return resultado.getResponse().getCookie(COOKIE);
	}

	// --- Login ---

	@Test
	void conCredencialesCorrectasDevuelveElUsuarioYCreaLaCookieDeSesion() throws Exception {
		mockMvc.perform(post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"username\":\"ana\",\"password\":\"" + CLAVE + "\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.username").value("ana"))
				.andExpect(jsonPath("$.rol").value("USUARIO"))
				.andExpect(cookie().exists(COOKIE))
				.andExpect(cookie().httpOnly(COOKIE, true))
				.andExpect(cookie().path(COOKIE, "/"))
				.andExpect(cookie().maxAge(COOKIE, 8 * 3600))
				.andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("SameSite=Strict")));
	}

	@Test
	void laRespuestaDelLoginNoIncluyeLaContraseniaNiElHash() throws Exception {
		String cuerpo = login("ana", CLAVE).getResponse().getContentAsString();

		assertThat(cuerpo).doesNotContain("password").doesNotContain("Hash").doesNotContain(CLAVE);
		assertThat(cuerpo).isEqualTo("{\"username\":\"ana\",\"rol\":\"USUARIO\"}");
	}

	@Test
	void ignoraMayusculasYEspaciosEnElUsuario() throws Exception {
		mockMvc.perform(post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"username\":\"  ANA \",\"password\":\"" + CLAVE + "\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.username").value("ana"));
	}

	@Test
	void conUnaContraseniaIncorrectaResponde401SinCookie() throws Exception {
		mockMvc.perform(post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"username\":\"ana\",\"password\":\"incorrecta-123\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.general").value("Usuario o contraseña incorrectos"))
				.andExpect(cookie().doesNotExist(COOKIE));
	}

	@Test
	void conUnUsuarioInexistenteResponde401ConElMismoMensaje() throws Exception {
		mockMvc.perform(post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"username\":\"fantasma\",\"password\":\"" + CLAVE + "\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.general").value("Usuario o contraseña incorrectos"))
				.andExpect(cookie().doesNotExist(COOKIE));
	}

	@Test
	void sinUsuarioNiContraseniaResponde400ConUnMensajePorCampo() throws Exception {
		mockMvc.perform(post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.username").value("El usuario es obligatorio"))
				.andExpect(jsonPath("$.password").value("La contraseña es obligatoria"))
				.andExpect(cookie().doesNotExist(COOKIE));
	}

	@Test
	void rechazaUnaContraseniaDeMasDeSetentaYDosCaracteres() throws Exception {
		mockMvc.perform(post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"username\":\"ana\",\"password\":\"" + "a".repeat(73) + "\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.password").value("La contraseña no puede superar los 72 caracteres"));
	}

	@Test
	void conUnJsonMalFormadoResponde400() throws Exception {
		mockMvc.perform(post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{esto no es json"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.general").exists());
	}

	@Test
	void despuesDeCincoFallosBloqueaAlUsuarioAunqueLaContraseniaSeaCorrecta() throws Exception {
		crearUsuario("bloqueada", Rol.ADMIN);

		for (int i = 0; i < 5; i++) {
			assertThat(login("bloqueada", "incorrecta-123").getResponse().getStatus()).isEqualTo(401);
		}

		MvcResult bloqueo = mockMvc.perform(post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"username\":\"bloqueada\",\"password\":\"" + CLAVE + "\"}"))
				.andExpect(status().isTooManyRequests())
				.andExpect(jsonPath("$.general").value(containsString("Demasiados intentos")))
				.andExpect(jsonPath("$.general").value(containsString("15 minutos")))
				// Retry-After: cuántos segundos esperar (casi los 15 minutos de la ventana).
				.andExpect(header().exists(HttpHeaders.RETRY_AFTER))
				.andExpect(cookie().doesNotExist(COOKIE))
				.andReturn();

		long segundos = Long.parseLong(bloqueo.getResponse().getHeader(HttpHeaders.RETRY_AFTER));
		assertThat(segundos).isBetween(14L * 60, 15L * 60 + 1);
	}

	@Test
	void elBloqueoDeUnUsuarioNoAfectaAOtro() throws Exception {
		crearUsuario("bloqueado-aparte", Rol.ADMIN);
		for (int i = 0; i < 5; i++) {
			login("bloqueado-aparte", "incorrecta-123");
		}

		mockMvc.perform(post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"username\":\"ana\",\"password\":\"" + CLAVE + "\"}"))
				.andExpect(status().isOk());
	}

	@Test
	void unLoginCorrectoReiniciaElContadorDeFallos() throws Exception {
		crearUsuario("reinicia", Rol.USUARIO);

		for (int i = 0; i < 4; i++) {
			login("reinicia", "incorrecta-123");
		}
		assertThat(login("reinicia", CLAVE).getResponse().getStatus()).isEqualTo(200);
		for (int i = 0; i < 4; i++) {
			login("reinicia", "incorrecta-123");
		}

		assertThat(login("reinicia", CLAVE).getResponse().getStatus()).isEqualTo(200);
	}

	// --- Sesión: /me, tokens inválidos y logout ---

	@Test
	void conLaCookieDelLoginMeDiceQuienEstaLogueado() throws Exception {
		Cookie sesion = sesionDe("ana");

		mockMvc.perform(get("/api/auth/me").cookie(sesion))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.username").value("ana"))
				.andExpect(jsonPath("$.rol").value("USUARIO"));
	}

	@Test
	void sinSesionResponde401EnJson() throws Exception {
		mockMvc.perform(get("/api/auth/me"))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
				.andExpect(jsonPath("$.general").value("No autenticado"));
	}

	@Test
	void rechazaUnTokenManipuladoOQueNoEsUnToken() throws Exception {
		Cookie sesion = sesionDe("ana");

		mockMvc.perform(get("/api/auth/me").cookie(new Cookie(COOKIE, sesion.getValue() + "x")))
				.andExpect(status().isUnauthorized());
		mockMvc.perform(get("/api/auth/me").cookie(new Cookie(COOKIE, "esto-no-es-un-token")))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void rechazaUnTokenFirmadoConOtraClave() throws Exception {
		Instant ahora = Instant.now();
		String ajeno = TokensDePrueba.firmar(OTRO_SECRETO, "pipo", "ana", "ADMIN", ahora, ahora.plusSeconds(3600));

		mockMvc.perform(get("/api/productos").cookie(new Cookie(COOKIE, ajeno)))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void rechazaUnTokenVencido() throws Exception {
		String vencido = TokensDePrueba.vencido(SECRETO, "ana", "USUARIO");

		mockMvc.perform(get("/api/productos").cookie(new Cookie(COOKIE, vencido)))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void rechazaUnTokenBienFirmadoPeroDeOtroEmisor() throws Exception {
		Instant ahora = Instant.now();
		String otroEmisor = TokensDePrueba.firmar(SECRETO, "otra-aplicacion", "ana", "ADMIN", ahora,
				ahora.plusSeconds(3600));

		mockMvc.perform(get("/api/productos").cookie(new Cookie(COOKIE, otroEmisor)))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void noAceptaElTokenEnElHeaderAuthorizationSoloEnLaCookie() throws Exception {
		Cookie sesion = sesionDe("ana");

		mockMvc.perform(get("/api/productos").header(HttpHeaders.AUTHORIZATION, "Bearer " + sesion.getValue()))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void unaCookieVaciaEsComoNoTenerSesion() throws Exception {
		mockMvc.perform(get("/api/auth/me").cookie(new Cookie(COOKIE, "")))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void elLogoutBorraLaCookieYNoPideSesion() throws Exception {
		mockMvc.perform(post("/api/auth/logout"))
				.andExpect(status().isNoContent())
				.andExpect(cookie().maxAge(COOKIE, 0))
				.andExpect(cookie().value(COOKIE, ""))
				.andExpect(cookie().httpOnly(COOKIE, true));
	}

	@Test
	void elLogoutFuncionaTambienConUnTokenVencido() throws Exception {
		String vencido = TokensDePrueba.vencido(SECRETO, "ana", "USUARIO");

		mockMvc.perform(post("/api/auth/logout").cookie(new Cookie(COOKIE, vencido)))
				.andExpect(status().isNoContent())
				.andExpect(cookie().maxAge(COOKIE, 0));
	}

	// --- Cierre de sesiones (versión de sesión) ---

	@Test
	void despuesDelLogoutElTokenAnteriorDa401() throws Exception {
		Cookie sesion = sesionDe("ana");
		mockMvc.perform(get("/api/auth/me").cookie(sesion)).andExpect(status().isOk());

		mockMvc.perform(post("/api/auth/logout").cookie(sesion))
				.andExpect(status().isNoContent())
				.andExpect(cookie().maxAge(COOKIE, 0));

		mockMvc.perform(get("/api/auth/me").cookie(sesion)).andExpect(status().isUnauthorized());
	}

	@Test
	void elLogoutCierraLasSesionesDeTodosLosDispositivosYUnLoginNuevoFunciona() throws Exception {
		Cookie celular = sesionDe("ana");
		Cookie compu = sesionDe("ana");

		mockMvc.perform(post("/api/auth/logout").cookie(celular)).andExpect(status().isNoContent());

		mockMvc.perform(get("/api/auth/me").cookie(compu)).andExpect(status().isUnauthorized());
		Cookie nueva = sesionDe("ana");
		mockMvc.perform(get("/api/auth/me").cookie(nueva))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.username").value("ana"));
	}

	@Test
	void unTokenViejoNoPuedeCerrarLaSesionVigente() throws Exception {
		Cookie vieja = sesionDe("ana");
		mockMvc.perform(post("/api/auth/logout").cookie(vieja)).andExpect(status().isNoContent());
		Cookie vigente = sesionDe("ana");

		mockMvc.perform(post("/api/auth/logout").cookie(vieja)).andExpect(status().isNoContent());

		mockMvc.perform(get("/api/auth/me").cookie(vigente)).andExpect(status().isOk());
	}

	@Test
	void unTokenSinVersionDeSesionNoVale() throws Exception {
		Instant ahora = Instant.now();
		String sinVersion = TokensDePrueba.firmar(SECRETO, "pipo", "ana", "USUARIO", ahora, ahora.plusSeconds(3600));

		mockMvc.perform(get("/api/auth/me").cookie(new Cookie(COOKIE, sinVersion)))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void restablecerLaClaveCierraLasSesionesAbiertas() throws Exception {
		Cookie sesion = sesionDe("ana");
		String codigo = tokens.crear(repository.findByUsername("ana").orElseThrow(), TipoToken.RECUPERACION);

		mockMvc.perform(post("/api/auth/restablecer-clave")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"token\":\"" + codigo + "\",\"password\":\"clave-nueva-123\"}"))
				.andExpect(status().isNoContent());

		mockMvc.perform(get("/api/auth/me").cookie(sesion)).andExpect(status().isUnauthorized());
		mockMvc.perform(post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"username\":\"ana\",\"password\":\"clave-nueva-123\"}"))
				.andExpect(status().isOk());
	}

	@Test
	void cambiarElRolDeAlguienCierraSusSesiones() throws Exception {
		crearUsuario("jefa", Rol.ADMIN);
		Cookie admin = sesionDe("jefa");
		Cookie sesionDeAna = sesionDe("ana");
		Long idDeAna = repository.findByUsername("ana").orElseThrow().getId();

		mockMvc.perform(put("/api/usuarios/" + idDeAna + "/rol").cookie(admin)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"rol\":\"ADMIN\"}"))
				.andExpect(status().isOk());

		mockMvc.perform(get("/api/auth/me").cookie(sesionDeAna)).andExpect(status().isUnauthorized());
		mockMvc.perform(get("/api/auth/me").cookie(admin)).andExpect(status().isOk());
	}

	@Test
	void elLoginFuncionaAunqueElNavegadorTengaUnaCookieVencida() throws Exception {
		// Caso real: la sesión venció (o el backend se reinició con otra clave) y la cookie vieja sigue en
		// el navegador. Con la pantalla de login abierta, entrar tiene que funcionar igual.
		String vencido = TokensDePrueba.vencido(SECRETO, "ana", "USUARIO");

		mockMvc.perform(post("/api/auth/login")
				.cookie(new Cookie(COOKIE, vencido))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"username\":\"ana\",\"password\":\"" + CLAVE + "\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.username").value("ana"));
	}

	@Test
	void elLoginFuncionaAunqueLaCookieVengaDeUnaClaveAnterior() throws Exception {
		Instant ahora = Instant.now();
		String deOtraClave = TokensDePrueba.firmar(OTRO_SECRETO, "pipo", "ana", "USUARIO", ahora,
				ahora.plusSeconds(3600));

		mockMvc.perform(post("/api/auth/login")
				.cookie(new Cookie(COOKIE, deOtraClave))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"username\":\"ana\",\"password\":\"" + CLAVE + "\"}"))
				.andExpect(status().isOk());
	}

	// --- Cabeceras de seguridad de la API ---

	@Test
	void lasRespuestasDeLaApiLlevanUnaCspQueNoPermiteCargarNada() throws Exception {
		mockMvc.perform(post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"username\":\"ana\",\"password\":\"" + CLAVE + "\"}"))
				.andExpect(header().string("Content-Security-Policy", "default-src 'none'; frame-ancestors 'none'"))
				.andExpect(header().string("X-Content-Type-Options", "nosniff"))
				.andExpect(header().string("X-Frame-Options", "DENY"));
	}

	@Test
	void tambienLasRespuestasDeErrorLlevanLaCsp() throws Exception {
		mockMvc.perform(get("/api/productos"))
				.andExpect(status().isUnauthorized())
				.andExpect(header().string("Content-Security-Policy", "default-src 'none'; frame-ancestors 'none'"));
	}

	// --- Rutas protegidas ---

	@ParameterizedTest
	@CsvSource({
			"GET,/api/ping",
			"GET,/api/productos",
			"POST,/api/productos",
			"PUT,/api/productos/1",
			"DELETE,/api/productos/1",
			"GET,/api/auth/me" })
	void todaLaApiExigeSesionSalvoLoginYLogout(String metodo, String ruta) throws Exception {
		mockMvc.perform(request(HttpMethod.valueOf(metodo), ruta)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.general").value("No autenticado"));
	}

	@ParameterizedTest
	@EnumSource(Rol.class)
	void conSesionCualquierRolPuedeUsarLaApi(Rol rol) throws Exception {
		String username = "rol-" + rol.name().toLowerCase();
		crearUsuario(username, rol);
		Cookie sesion = sesionDe(username);

		mockMvc.perform(get("/api/productos").cookie(sesion)).andExpect(status().isOk());
		mockMvc.perform(get("/api/ping").cookie(sesion)).andExpect(status().isOk());
		mockMvc.perform(get("/api/auth/me").cookie(sesion))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.rol").value(rol.name()));
	}

	// --- CORS junto con la seguridad ---

	@Test
	void laPeticionPreviaDeCorsNoPideSesion() throws Exception {
		// El navegador manda un OPTIONS sin cookie antes de un PUT desde otro origen: si la seguridad
		// lo frenara con 401, el front nunca podría llamar a la API.
		mockMvc.perform(options("/api/productos/1")
				.header(HttpHeaders.ORIGIN, ORIGEN_PERMITIDO)
				.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "PUT"))
				.andExpect(status().isOk())
				.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, ORIGEN_PERMITIDO));
	}

	@Test
	void unOrigenNoPermitidoSigueRechazadoAunqueTengaSesion() throws Exception {
		Cookie sesion = sesionDe("ana");

		mockMvc.perform(get("/api/productos").cookie(sesion).header(HttpHeaders.ORIGIN, "http://sitio-malo.com"))
				.andExpect(status().isForbidden());
	}

}
