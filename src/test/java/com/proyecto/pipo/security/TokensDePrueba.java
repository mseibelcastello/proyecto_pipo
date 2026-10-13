package com.proyecto.pipo.security;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

import javax.crypto.spec.SecretKeySpec;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

// Firma tokens con los datos que el test quiera (emisor, fechas, clave): JwtService solo crea tokens
// "buenos", así que para probar los malos (vencidos, de otro emisor) hay que armarlos a mano.
public final class TokensDePrueba {

	private TokensDePrueba() {
	}

	public static String firmar(String secreto, String emisor, String usuario, String rol, Instant emitido,
			Instant vence) {
		SecretKeySpec clave = new SecretKeySpec(secreto.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.issuer(emisor)
				.subject(usuario)
				.issuedAt(emitido)
				.expiresAt(vence)
				.claim("rol", rol)
				.build();
		return new NimbusJwtEncoder(new ImmutableSecret<>(clave))
				.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
				.getTokenValue();
	}

	// Un token que venció hace 5 minutos. Spring tolera 60 segundos de desfase de reloj, así que
	// con menos tiempo el token todavía se aceptaría.
	public static String vencido(String secreto, String usuario, String rol) {
		Instant ahora = Instant.now();
		return firmar(secreto, "pipo", usuario, rol, ahora.minusSeconds(3600), ahora.minusSeconds(300));
	}

}
