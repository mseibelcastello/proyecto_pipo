package com.proyecto.pipo.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.HexFormat;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.proyecto.pipo.exception.TokenInvalidoException;
import com.proyecto.pipo.model.TipoToken;
import com.proyecto.pipo.model.TokenUsuario;
import com.proyecto.pipo.model.Usuario;
import com.proyecto.pipo.repository.TokenUsuarioRepository;

import lombok.RequiredArgsConstructor;

// Crea y gasta los links de un solo uso. El código (32 bytes al azar, 256 bits: no hace falta limitar intentos para adivinarlo) solo existe en el mail; en la base queda
// su hash SHA-256. Cada usuario tiene a lo sumo un link vigente de cada tipo.
@Service
@RequiredArgsConstructor
public class TokenUsuarioService {

	static final Duration VIGENCIA_VERIFICACION = Duration.ofHours(24);
	static final Duration VIGENCIA_RECUPERACION = Duration.ofHours(1);

	private static final int BYTES_DEL_CODIGO = 32;
	private static final SecureRandom AZAR = new SecureRandom();

	private final TokenUsuarioRepository repository;

	// Devuelve el código para armar el link. Un link anterior del mismo tipo deja de valer.
	@Transactional
	public String crear(Usuario usuario, TipoToken tipo) {
		repository.deleteByUsuarioIdAndTipo(usuario.getId(), tipo);

		byte[] bytes = new byte[BYTES_DEL_CODIGO];
		AZAR.nextBytes(bytes);
		String codigo = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

		Duration vigencia = tipo == TipoToken.VERIFICACION ? VIGENCIA_VERIFICACION : VIGENCIA_RECUPERACION;
		repository.save(new TokenUsuario(null, usuario, tipo, hash(codigo),
				System.currentTimeMillis() + vigencia.toMillis()));
		return codigo;
	}

	// Gasta el link: devuelve el usuario al que pertenece y lo borra, así no se puede usar dos veces. El borrado es el
	// que decide: si otro pedido simultáneo ya lo gastó, no hay fila que borrar y este falla.
	@Transactional
	public Usuario consumir(String codigo, TipoToken tipo) {
		TokenUsuario token = repository.findByHashAndTipo(hash(codigo), tipo)
				.orElseThrow(TokenInvalidoException::new);
		Usuario usuario = token.getUsuario();
		boolean vencido = token.getVenceEn() < System.currentTimeMillis();
		if (repository.borrarPorHash(token.getHash()) == 0 || vencido) {
			throw new TokenInvalidoException();
		}
		return usuario;
	}

	static String hash(String codigo) {
		try {
			byte[] resumen = MessageDigest.getInstance("SHA-256").digest(codigo.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(resumen);
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}

}
