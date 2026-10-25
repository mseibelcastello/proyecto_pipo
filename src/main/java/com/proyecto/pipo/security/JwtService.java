package com.proyecto.pipo.security;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Service;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.proyecto.pipo.model.Usuario;

import lombok.extern.slf4j.Slf4j;

// Firma (HS256) y valida los JWT. La clave sale de PIPO_JWT_SECRET (mínimo 32 caracteres).
// Solo en "dev" y "test" se permite no definirla: se genera una al azar y los tokens dejan de
// valer al reiniciar. En cualquier otro perfil la app no arranca sin ella.
@Slf4j
@Service
public class JwtService {

	static final String EMISOR = "pipo";
	static final String CLAIM_ROL = "rol";
	static final String CLAIM_VERSION = "ver";
	private static final int LARGO_MINIMO_SECRETO = 32;

	private final JwtEncoder encoder;
	private final JwtDecoder decoder;
	private final Duration duracion;

	public JwtService(@Value("${pipo.jwt.secret:}") String secreto,
			@Value("${pipo.jwt.expiration:8h}") Duration duracion,
			Environment entorno) {
		SecretKeySpec clave = new SecretKeySpec(bytesDelSecreto(secreto, entorno), "HmacSHA256");
		this.duracion = duracion;
		this.encoder = new NimbusJwtEncoder(new ImmutableSecret<>(clave));
		NimbusJwtDecoder decodificador = NimbusJwtDecoder.withSecretKey(clave).macAlgorithm(MacAlgorithm.HS256).build();
		// Además de la firma y el vencimiento, se exige que el emisor sea esta app.
		decodificador.setJwtValidator(JwtValidators.createDefaultWithIssuer(EMISOR));
		this.decoder = decodificador;
	}

	private static byte[] bytesDelSecreto(String secreto, Environment entorno) {
		if (secreto.isBlank()) {
			if (!entorno.acceptsProfiles(Profiles.of("dev", "test"))) {
				throw new IllegalStateException(
						"Falta la variable de entorno PIPO_JWT_SECRET (mínimo " + LARGO_MINIMO_SECRETO + " caracteres)");
			}
			log.warn("PIPO_JWT_SECRET no está definida: se usa una clave al azar y las sesiones se pierden al reiniciar");
			byte[] aleatoria = new byte[LARGO_MINIMO_SECRETO];
			new SecureRandom().nextBytes(aleatoria);
			return aleatoria;
		}
		byte[] bytes = secreto.getBytes(StandardCharsets.UTF_8);
		if (bytes.length < LARGO_MINIMO_SECRETO) {
			throw new IllegalStateException("PIPO_JWT_SECRET debe tener al menos " + LARGO_MINIMO_SECRETO + " caracteres");
		}
		return bytes;
	}

	public String crear(Usuario usuario) {
		Instant ahora = Instant.now();
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.issuer(EMISOR)
				.subject(usuario.getUsername())
				.issuedAt(ahora)
				.expiresAt(ahora.plus(duracion))
				.claim(CLAIM_ROL, usuario.getRol().name())
				.claim(CLAIM_VERSION, usuario.getVersionSesion())
				.build();
		JwsHeader cabecera = JwsHeader.with(MacAlgorithm.HS256).build();
		return encoder.encode(JwtEncoderParameters.from(cabecera, claims)).getTokenValue();
	}

	// La versión de sesión con la que se emitió el token; -1 si no trae (tokens anteriores a esta versión), que
	// nunca coincide con la de la base.
	public static int versionDe(Jwt jwt) {
		return jwt.getClaims().get(CLAIM_VERSION) instanceof Number numero ? numero.intValue() : -1;
	}

	// Quién es y con qué versión de sesión, si el token es válido (firma, emisor y vencimiento); vacío si no.
	public Optional<Identidad> identificar(String token) {
		try {
			Jwt jwt = decoder.decode(token);
			return Optional.of(new Identidad(jwt.getSubject(), versionDe(jwt)));
		} catch (JwtException e) {
			return Optional.empty();
		}
	}

	public record Identidad(String username, int version) {
	}

	public JwtDecoder decoder() {
		return decoder;
	}

	public Duration duracion() {
		return duracion;
	}

}
