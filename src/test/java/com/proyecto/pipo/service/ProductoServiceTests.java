package com.proyecto.pipo.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.proyecto.pipo.dto.ProductoRequest;
import com.proyecto.pipo.dto.ProductoResponse;
import com.proyecto.pipo.exception.ProductoNoEncontradoException;
import com.proyecto.pipo.model.Producto;
import com.proyecto.pipo.model.TipoProducto;
import com.proyecto.pipo.repository.ProductoRepository;
import com.proyecto.pipo.repository.StockDiarioRepository;

@ExtendWith(MockitoExtension.class)
class ProductoServiceTests {

	@Mock
	private ProductoRepository repository;

	@Mock
	private StockDiarioRepository stockRepository;

	@InjectMocks
	private ProductoService service;

	private ProductoRequest request(String nombre, String precio, TipoProducto tipo) {
		ProductoRequest datos = new ProductoRequest();
		datos.setNombre(nombre);
		datos.setPrecio(new BigDecimal(precio));
		datos.setTipo(tipo);
		return datos;
	}

	@Test
	void listaConvierteLasEntidadesEnRespuestas() {
		when(repository.findAll()).thenReturn(List.of(
				new Producto(1L, "Muzzarella", new BigDecimal("9000"), TipoProducto.PIZZA),
				new Producto(2L, "Carne", new BigDecimal("1800"), TipoProducto.EMPANADA)));

		assertThat(service.listar()).containsExactly(
				new ProductoResponse(1L, "Muzzarella", new BigDecimal("9000"), TipoProducto.PIZZA),
				new ProductoResponse(2L, "Carne", new BigDecimal("1800"), TipoProducto.EMPANADA));
	}

	@Test
	void listaVaciaSiNoHayProductos() {
		when(repository.findAll()).thenReturn(List.of());

		assertThat(service.listar()).isEmpty();
	}

	@Test
	void crearGuardaConElNombreSinEspacios() {
		// Se anota el id que llega a save() antes de que el stub le asigne el 7, porque
		// el captor guarda el mismo objeto y lo vería ya modificado.
		AtomicReference<Long> idAlGuardar = new AtomicReference<>(-1L);
		when(repository.save(any(Producto.class))).thenAnswer(inv -> {
			Producto p = inv.getArgument(0);
			idAlGuardar.set(p.getId());
			p.setId(7L);
			return p;
		});

		ProductoResponse respuesta = service.crear(request("  Fugazzeta  ", "9500.50", TipoProducto.PIZZA));

		ArgumentCaptor<Producto> guardado = ArgumentCaptor.forClass(Producto.class);
		verify(repository).save(guardado.capture());
		assertThat(idAlGuardar.get()).isNull();
		assertThat(guardado.getValue().getNombre()).isEqualTo("Fugazzeta");
		assertThat(respuesta).isEqualTo(
				new ProductoResponse(7L, "Fugazzeta", new BigDecimal("9500.50"), TipoProducto.PIZZA));
	}

	@ParameterizedTest
	@ValueSource(strings = { "Fugazzeta", "  Fugazzeta", "Fugazzeta  ", "\t Fugazzeta \n" })
	void crearRecortaEspaciosTabulacionesYSaltosDeLinea(String nombreCrudo) {
		when(repository.save(any(Producto.class))).thenAnswer(inv -> inv.getArgument(0));

		ProductoResponse respuesta = service.crear(request(nombreCrudo, "9500", TipoProducto.PIZZA));

		assertThat(respuesta.nombre()).isEqualTo("Fugazzeta");
	}

	@Test
	void actualizarRecortaElNombre() {
		Producto existente = new Producto(1L, "Muzzarella", new BigDecimal("9000"), TipoProducto.PIZZA);
		when(repository.findById(1L)).thenReturn(Optional.of(existente));
		when(repository.save(existente)).thenReturn(existente);

		ProductoResponse respuesta = service.actualizar(1L, request("   Muzza especial  ", "9900", TipoProducto.PIZZA));

		assertThat(existente.getNombre()).isEqualTo("Muzza especial");
		assertThat(respuesta.nombre()).isEqualTo("Muzza especial");
	}

	@Test
	void actualizarConservaElIdDelProducto() {
		Producto existente = new Producto(5L, "Carne", new BigDecimal("1800"), TipoProducto.EMPANADA);
		when(repository.findById(5L)).thenReturn(Optional.of(existente));
		when(repository.save(existente)).thenReturn(existente);

		ProductoResponse respuesta = service.actualizar(5L, request("Carne picante", "1900", TipoProducto.EMPANADA));

		assertThat(respuesta.id()).isEqualTo(5L);
	}

	@Test
	void actualizarCambiaTodosLosCampos() {
		Producto existente = new Producto(1L, "Muzzarella", new BigDecimal("9000"), TipoProducto.PIZZA);
		when(repository.findById(1L)).thenReturn(Optional.of(existente));
		when(repository.save(existente)).thenReturn(existente);

		ProductoResponse respuesta = service.actualizar(1L, request(" Carne ", "1900", TipoProducto.EMPANADA));

		assertThat(respuesta).isEqualTo(new ProductoResponse(1L, "Carne", new BigDecimal("1900"), TipoProducto.EMPANADA));
	}

	@Test
	void actualizarFallaSiNoExiste() {
		when(repository.findById(99L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> service.actualizar(99L, request("x", "1", TipoProducto.PIZZA)))
				.isInstanceOf(ProductoNoEncontradoException.class)
				.hasMessage("No existe el producto 99");
		verify(repository, never()).save(any());
	}

	@Test
	void eliminarBorraElProducto() {
		when(repository.existsById(1L)).thenReturn(true);

		service.eliminar(1L);

		verify(repository).deleteById(1L);
	}

	@Test
	void eliminarTambienBorraSuStock() {
		when(repository.existsById(1L)).thenReturn(true);

		service.eliminar(1L);

		verify(stockRepository).deleteByProductoId(1L);
	}

	@Test
	void eliminarFallaSiNoExiste() {
		when(repository.existsById(99L)).thenReturn(false);

		assertThatThrownBy(() -> service.eliminar(99L))
				.isInstanceOf(ProductoNoEncontradoException.class)
				.hasMessage("No existe el producto 99");
		verify(repository, never()).deleteById(any());
		verify(stockRepository, never()).deleteByProductoId(any());
	}

}
