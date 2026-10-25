package com.proyecto.pipo.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.proyecto.pipo.dto.StockRequest;
import com.proyecto.pipo.dto.StockResponse;
import com.proyecto.pipo.exception.CantidadInferiorAVendidoException;
import com.proyecto.pipo.exception.ProductoNoEncontradoException;
import com.proyecto.pipo.exception.SinStockPrevioException;
import com.proyecto.pipo.exception.StockInsuficienteException;
import com.proyecto.pipo.model.Producto;
import com.proyecto.pipo.model.StockDiario;
import com.proyecto.pipo.model.TipoProducto;
import com.proyecto.pipo.repository.ProductoRepository;
import com.proyecto.pipo.repository.StockDiarioRepository;

// Lógica del servicio con los repositorios simulados (sin levantar Spring).
@ExtendWith(MockitoExtension.class)
class StockServiceTests {

	private static final LocalDate HOY = LocalDate.now();

	@Mock
	private StockDiarioRepository stockRepository;

	@Mock
	private ProductoRepository productoRepository;

	@InjectMocks
	private StockService service;

	private final Producto muzzarella = new Producto(1L, "Muzzarella", new BigDecimal("9000"), TipoProducto.PIZZA);
	private final Producto carne = new Producto(2L, "Carne", new BigDecimal("1800"), TipoProducto.EMPANADA);

	private StockRequest pedido(Long productoId, Integer cantidad) {
		StockRequest.ItemStock item = new StockRequest.ItemStock();
		item.setProductoId(productoId);
		item.setCantidad(cantidad);
		StockRequest request = new StockRequest();
		request.setItems(List.of(item));
		return request;
	}

	@Test
	void obtenerIncluyeLosProductosSinCargaConCero() {
		when(productoRepository.findAll()).thenReturn(List.of(muzzarella, carne));
		when(stockRepository.findByFecha(HOY)).thenReturn(List.of(new StockDiario(1L, muzzarella, HOY, 20, 14)));

		List<StockResponse> stock = service.obtenerDeHoy();

		assertThat(stock).containsExactly(
				new StockResponse(1L, "Muzzarella", TipoProducto.PIZZA, HOY, 20, 14),
				new StockResponse(2L, "Carne", TipoProducto.EMPANADA, HOY, 0, 0));
	}

	@Test
	void guardarCreaElStockDeHoy() {
		when(productoRepository.findAllById(any())).thenReturn(List.of(muzzarella));
		when(stockRepository.findByFecha(HOY)).thenReturn(List.of());

		service.guardarDeHoy(pedido(1L, 20));

		ArgumentCaptor<StockDiario> captor = ArgumentCaptor.forClass(StockDiario.class);
		verify(stockRepository).save(captor.capture());
		assertThat(captor.getValue().getProducto()).isSameAs(muzzarella);
		assertThat(captor.getValue().getFecha()).isEqualTo(HOY);
		assertThat(captor.getValue().getCantidadInicial()).isEqualTo(20);
		assertThat(captor.getValue().getCantidadDisponible()).isEqualTo(20);
	}

	@Test
	void guardarConservaLoYaVendido() {
		// Se cargaron 20 y quedan 15: ya se vendieron 5.
		StockDiario existente = new StockDiario(7L, muzzarella, HOY, 20, 15);
		when(productoRepository.findAllById(any())).thenReturn(List.of(muzzarella));
		when(stockRepository.findByFecha(HOY)).thenReturn(List.of(existente));

		service.guardarDeHoy(pedido(1L, 30));

		ArgumentCaptor<StockDiario> captor = ArgumentCaptor.forClass(StockDiario.class);
		verify(stockRepository).save(captor.capture());
		assertThat(captor.getValue().getId()).isEqualTo(7L);
		assertThat(captor.getValue().getCantidadInicial()).isEqualTo(30);
		assertThat(captor.getValue().getCantidadDisponible()).isEqualTo(25);
	}

	@Test
	void guardarRechazaUnaCantidadMenorALoVendido() {
		// Se cargaron 20 y quedan 5: ya se vendieron 15.
		when(productoRepository.findAllById(any())).thenReturn(List.of(muzzarella));
		when(stockRepository.findByFecha(HOY)).thenReturn(List.of(new StockDiario(7L, muzzarella, HOY, 20, 5)));

		assertThatThrownBy(() -> service.guardarDeHoy(pedido(1L, 10)))
				.isInstanceOf(CantidadInferiorAVendidoException.class)
				.hasMessageContaining("ya vendió 15 unidades");
		verify(stockRepository, never()).save(any());
	}

	@Test
	void guardarFallaSiElProductoNoExiste() {
		when(productoRepository.findAllById(any())).thenReturn(List.of());
		when(stockRepository.findByFecha(HOY)).thenReturn(List.of());

		assertThatThrownBy(() -> service.guardarDeHoy(pedido(99L, 5)))
				.isInstanceOf(ProductoNoEncontradoException.class)
				.hasMessage("No existe el producto 99");
		verify(stockRepository, never()).save(any());
	}

	@Test
	void copiarAyerUsaLasCantidadesInicialesDelDiaAnterior() {
		LocalDate ayer = HOY.minusDays(1);
		StockDiario deAyer = new StockDiario(3L, muzzarella, ayer, 12, 3);
		when(stockRepository.findFirstByFechaBeforeOrderByFechaDesc(HOY)).thenReturn(Optional.of(deAyer));
		when(stockRepository.findByFecha(ayer)).thenReturn(List.of(deAyer));
		when(productoRepository.findAllById(any())).thenReturn(List.of(muzzarella));

		service.copiarAyerAHoy();

		ArgumentCaptor<StockDiario> captor = ArgumentCaptor.forClass(StockDiario.class);
		verify(stockRepository).save(captor.capture());
		assertThat(captor.getValue().getFecha()).isEqualTo(HOY);
		assertThat(captor.getValue().getCantidadInicial()).isEqualTo(12);
		assertThat(captor.getValue().getCantidadDisponible()).isEqualTo(12);
	}

	@Test
	void copiarAyerFallaSiNuncaSeCargoStock() {
		when(stockRepository.findFirstByFechaBeforeOrderByFechaDesc(HOY)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> service.copiarAyerAHoy()).isInstanceOf(SinStockPrevioException.class);
		verify(stockRepository, never()).save(any());
	}

	@Test
	void descontarRestaCuandoAlcanza() {
		when(stockRepository.descontar(1L, HOY, 3)).thenReturn(1);

		service.descontar(1L, HOY, 3);

		verify(stockRepository).descontar(1L, HOY, 3);
	}

	@Test
	void descontarFallaSiNoAlcanza() {
		when(stockRepository.descontar(anyLong(), any(LocalDate.class), anyInt())).thenReturn(0);

		assertThatThrownBy(() -> service.descontar(1L, HOY, 50))
				.isInstanceOf(StockInsuficienteException.class)
				.hasMessage("No hay stock suficiente del producto 1");
	}

}
