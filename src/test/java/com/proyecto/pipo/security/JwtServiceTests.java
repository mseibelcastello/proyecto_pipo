package com.proyecto.pipo.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;

import com.proyecto.pipo.model.EstadoUsuario;
import com.proyecto.pipo.model.Rol;
import com.proyecto.pipo.model.Usuario;

class JwtServiceTests {

	private static final String SECRETO = "secreto-de-prueba-de-al-menos-32-caracteres";
	private static final String OTRO_SECRETO = "otro-secreto-distinto-de-al-menos-32-caracteres";
	private static final Usuario ANA = new Usuario(1L, "ana", "hash", Rol.USUARIO, EstadoUsuario.ACTIVO);

	private JwtService servicio(String secreto, Duration duracion, String... perfiles) {
		MockEnvironment entorno = new MockEnvironment();
		entorno.setActiveProfiles(perfiles);
		return new JwtService(secreto, duracion, entorno);
	}

	private static String base64Url(String texto) {
		return Base64.getUrlEncoder().withoutPadding().encodeToString(texto.getBytes(StandardCharsets.UTF_8));
	}

	@Test
	void creaUnTokenQueSeDecodificaConLosDatosDelUsuario() {
		JwtService servicio = servicio(SECRETO, Duration.ofHours(1));

		Jwt jwt = servicio.decoder().decode(servicio.crear(ANA));

		assertThat(jwt.getSubject()).isEqualTo("ana");
		assertThat(jwt.getClaimAsString("iss")).isEqualTo("pipo");
		assertThat(jwt.getClaimAsString("rol")).isEqualTo("USUARIO");
		assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt())).isEqualTo(Duration.ofHours(1));
	}

	@Test
	void elTokenLlevaLaVersionDeSesionYSePuedeIdentificar() {
		JwtService servicio = servicio(SECRETO, Duration.ofHours(1));
		Usuario ana = new Usuario(1L, "ana", "hash", Rol.USUARIO, EstadoUsuario.ACTIVO);
		ana.cerrarSesiones();
		String token = servicio.crear(ana);

		assertThat(JwtService.versionDe(servicio.decoder().decode(token))).isEqualTo(1);
		assertThat(servicio.identificar(token)).contains(new JwtService.Identidad("ana", 1));
	}

	@Test
	void identificarDevuelveVacioConUnTokenInvalidoOVencido() {
		JwtService servicio = servicio(SECRETO, Duration.ofHours(1));
		String ajeno = servicio(OTRO_SECRETO, Duration.ofHours(1)).crear(ANA);

		assertThat(servicio.identificar("basura")).isEmpty();
		assertThat(servicio.identificar(ajeno)).isEmpty();
		assertThat(servicio.identificar(TokensDePrueba.vencido(SECRETO, "ana", "USUARIO"))).isEmpty();
	}

	@Test
	void noGuardaLaContraseniaNiElHashEnElToken() {
		JwtService servicio = servicio(SECRETO, Duration.ofHours(1));

		Jwt jwt = servicio.decoder().decode(servicio.crear(ANA));

		assertThat(jwt.getClaims()).doesNotContainKeys("password", "passwordHash");
		assertThat(jwt.getClaims().values()).doesNotContain("hash");
	}

	@Test
	void guardaLaDuracionConfigurada() {
		assertThat(servicio(SECRETO, Duration.ofMinutes(30)).duracion()).isEqualTo(Duration.ofMinutes(30));
	}

	@Test
	void rechazaUnTokenVencido() {
		String vencido = TokensDePrueba.vencido(SECRETO, "ana", "USUARIO");

		assertThatThrownBy(() -> servicio(SECRETO, Duration.ofHours(1)).decoder().decode(vencido))
				.isInstanceOf(JwtException.class);
	}

	@Test
	void rechazaUnTokenFirmadoConOtraClave() {
		String ajeno = servicio(OTRO_SECRETO, Duration.ofHours(1)).crear(ANA);

		assertThatThrownBy(() -> servicio(SECRETO, Duration.ofHours(1)).decoder().decode(ajeno))
				.isInstanceOf(JwtException.class);
	}

	@Test
	void rechazaUnTokenConElRolAdulteradoPorqueLaFirmaNoCoincide() {
		JwtService servicio = servicio(SECRETO, Duration.ofHours(1));
		String[] partes = servicio.crear(ANA).split("\\.");
		String cuerpo = new String(Base64.getUrlDecoder().decode(partes[1]), StandardCharsets.UTF_8);
		assertThat(cuerpo).contains("USUARIO");

		// Un usuario de cocina intenta ascenderse a ADMIN editando el token sin poder volver a firmarlo.
		String adulterado = partes[0] + "." + base64Url(cuerpo.replace("USUARIO", "ADMIN")) + "." + partes[2];

		assertThatThrownBy(() -> servicio.decoder().decode(adulterado)).isInstanceOf(JwtException.class);
	}

	@Test
	void rechazaUnTokenSinFirma() {
		JwtService servicio = servicio(SECRETO, Duration.ofHours(1));
		String cuerpo = "{\"sub\":\"ana\",\"iss\":\"pipo\",\"rol\":\"ADMIN\",\"exp\":"
				+ Instant.now().plusSeconds(3600).getEpochSecond() + "}";

		// Ataque clásico: algoritmo "none", o sea un token que nadie firmó.
		String sinFirma = base64Url("{\"alg\":\"none\",\"typ\":\"JWT\"}") + "." + base64Url(cuerpo) + ".";

		assertThatThrownBy(() -> servicio.decoder().decode(sinFirma)).isInstanceOf(JwtException.class);
	}

	@Test
	void rechazaUnTokenBienFirmadoPeroDeOtroEmisor() {
		Instant ahora = Instant.now();
		String token = TokensDePrueba.firmar(SECRETO, "otra-aplicacion", "ana", "ADMIN", ahora,
				ahora.plusSeconds(3600));

		assertThatThrownBy(() -> servicio(SECRETO, Duration.ofHours(1)).decoder().decode(token))
				.isInstanceOf(JwtException.class);
	}

	@Test
	void rechazaTextoQueNoEsUnToken() {
		JwtService servicio = servicio(SECRETO, Duration.ofHours(1));

		assertThatThrownBy(() -> servicio.decoder().decode("esto-no-es-un-jwt")).isInstanceOf(JwtException.class);
		assertThatThrownBy(() -> servicio.decoder().decode("a.b.c")).isInstanceOf(JwtException.class);
	}

	@Test
	void sinClaveEnProduccionLaAplicacionNoArranca() {
		assertThatThrownBy(() -> servicio("", Duration.ofHours(1), "prod"))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("PIPO_JWT_SECRET");
	}

	@Test
	void sinClaveYSinPerfilConocidoLaAplicacionNoArranca() {
		assertThatThrownBy(() -> servicio("", Duration.ofHours(1)))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("PIPO_JWT_SECRET");
	}

	@ParameterizedTest
	@ValueSource(strings = { "dev", "test" })
	void sinClaveEnDevOTestUsaUnaAlAzarYLasSesionesNoSobrevivenAlReinicio(String perfil) {
		JwtService antes = servicio("", Duration.ofHours(1), perfil);
		JwtService despues = servicio("", Duration.ofHours(1), perfil);

		String token = antes.crear(ANA);

		assertThat(antes.decoder().decode(token).getSubject()).isEqualTo("ana");
		assertThatThrownBy(() -> despues.decoder().decode(token)).isInstanceOf(JwtException.class);
	}

	@ParameterizedTest
	@ValueSource(strings = { "dev", "test", "prod" })
	void rechazaUnaClaveCortaEnCualquierPerfil(String perfil) {
		String corta = "x".repeat(31);

		assertThatThrownBy(() -> servicio(corta, Duration.ofHours(1), perfil))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("32");
	}

	@Test
	void aceptaUnaClaveDeExactamente32Caracteres() {
		assertThatCode(() -> servicio("x".repeat(32), Duration.ofHours(1), "prod")).doesNotThrowAnyException();
	}

}
