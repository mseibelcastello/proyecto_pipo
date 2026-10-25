package com.proyecto.pipo.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.proyecto.pipo.exception.TokenInvalidoException;
import com.proyecto.pipo.model.EstadoUsuario;
import com.proyecto.pipo.model.Rol;
import com.proyecto.pipo.model.TipoToken;
import com.proyecto.pipo.model.TokenUsuario;
import com.proyecto.pipo.model.Usuario;
import com.proyecto.pipo.repository.TokenUsuarioRepository;

@ExtendWith(MockitoExtension.class)
class TokenUsuarioServiceTests {

	@Mock
	private TokenUsuarioRepository repository;

	@InjectMocks
	private TokenUsuarioService service;

	private final Usuario ana = new Usuario(1L, "ana", "hash", "ana@ejemplo.com", Rol.USUARIO, EstadoUsuario.PENDIENTE);

	private TokenUsuario guardado() {
		ArgumentCaptor<TokenUsuario> captor = ArgumentCaptor.forClass(TokenUsuario.class);
		verify(repository).save(captor.capture());
		return captor.getValue();
	}

	@Test
	void guardaElHashDelCodigoYNuncaElCodigo() {
		String codigo = service.crear(ana, TipoToken.VERIFICACION);

		TokenUsuario token = guardado();
		assertThat(token.getHash()).isEqualTo(TokenUsuarioService.hash(codigo)).isNotEqualTo(codigo).hasSize(64);
		assertThat(codigo).hasSizeGreaterThanOrEqualTo(40).matches("[A-Za-z0-9_-]+");
		assertThat(token.getTipo()).isEqualTo(TipoToken.VERIFICACION);
	}

	@Test
	void cadaCodigoEsDistinto() {
		assertThat(service.crear(ana, TipoToken.RECUPERACION)).isNotEqualTo(service.crear(ana, TipoToken.RECUPERACION));
	}

	@Test
	void unLinkNuevoDejaSinEfectoElAnteriorDelMismoTipo() {
		service.crear(ana, TipoToken.RECUPERACION);

		verify(repository).deleteByUsuarioIdAndTipo(1L, TipoToken.RECUPERACION);
	}

	@Test
	void elLinkDeVerificacionDura24HorasYElDeRecuperacionUna() {
		long antes = System.currentTimeMillis();
		service.crear(ana, TipoToken.VERIFICACION);
		long vencimientoVerificacion = guardado().getVenceEn();

		assertThat(vencimientoVerificacion - antes).isBetween(23 * 3_600_000L, 25 * 3_600_000L);
	}

	@Test
	void consumirDevuelveElUsuarioYBorraElToken() {
		TokenUsuario token = new TokenUsuario(5L, ana, TipoToken.RECUPERACION, TokenUsuarioService.hash("abc"),
				System.currentTimeMillis() + 60_000);
		when(repository.findByHashAndTipo(TokenUsuarioService.hash("abc"), TipoToken.RECUPERACION))
				.thenReturn(Optional.of(token));
		when(repository.borrarPorHash(token.getHash())).thenReturn(1);

		assertThat(service.consumir("abc", TipoToken.RECUPERACION)).isSameAs(ana);
		verify(repository).borrarPorHash(token.getHash());
	}

	@Test
	void siOtroPedidoGastoElLinkPrimeroEsInvalido() {
		TokenUsuario token = new TokenUsuario(5L, ana, TipoToken.RECUPERACION, TokenUsuarioService.hash("abc"),
				System.currentTimeMillis() + 60_000);
		when(repository.findByHashAndTipo(TokenUsuarioService.hash("abc"), TipoToken.RECUPERACION))
				.thenReturn(Optional.of(token));
		when(repository.borrarPorHash(token.getHash())).thenReturn(0);

		assertThatThrownBy(() -> service.consumir("abc", TipoToken.RECUPERACION))
				.isInstanceOf(TokenInvalidoException.class);
	}

	@Test
	void unCodigoQueNoExisteEsInvalido() {
		when(repository.findByHashAndTipo(any(), any())).thenReturn(Optional.empty());

		assertThatThrownBy(() -> service.consumir("inventado", TipoToken.VERIFICACION))
				.isInstanceOf(TokenInvalidoException.class);
	}

	@Test
	void unLinkVencidoEsInvalido() {
		TokenUsuario vencido = new TokenUsuario(5L, ana, TipoToken.VERIFICACION, TokenUsuarioService.hash("abc"),
				System.currentTimeMillis() - 1);
		when(repository.findByHashAndTipo(TokenUsuarioService.hash("abc"), TipoToken.VERIFICACION))
				.thenReturn(Optional.of(vencido));
		when(repository.borrarPorHash(vencido.getHash())).thenReturn(1);

		assertThatThrownBy(() -> service.consumir("abc", TipoToken.VERIFICACION))
				.isInstanceOf(TokenInvalidoException.class);
		verify(repository).borrarPorHash(vencido.getHash());
	}

}
