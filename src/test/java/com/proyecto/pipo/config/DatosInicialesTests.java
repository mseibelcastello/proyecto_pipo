package com.proyecto.pipo.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.CommandLineRunner;

import com.proyecto.pipo.model.Producto;
import com.proyecto.pipo.model.TipoProducto;
import com.proyecto.pipo.repository.ProductoRepository;

class DatosInicialesTests {

	private final ProductoRepository repository = mock(ProductoRepository.class);

	private CommandLineRunner runner() {
		return new DatosIniciales().cargarProductos(repository);
	}

	@Test
	@SuppressWarnings("unchecked")
	void cargaLosProductosDeEjemploSiLaBaseEstaVacia() throws Exception {
		when(repository.count()).thenReturn(0L);

		runner().run();

		ArgumentCaptor<List<Producto>> guardados = ArgumentCaptor.forClass(List.class);
		verify(repository).saveAll(guardados.capture());
		assertThat(guardados.getValue()).hasSize(4);
		assertThat(guardados.getValue()).extracting(Producto::getTipo)
				.containsOnly(TipoProducto.PIZZA, TipoProducto.EMPANADA);
		assertThat(guardados.getValue()).extracting(Producto::getId).containsOnlyNulls();
	}

	@Test
	void noDuplicaDatosSiYaHayProductos() throws Exception {
		when(repository.count()).thenReturn(4L);

		runner().run();

		verify(repository, never()).saveAll(anyIterable());
	}

}
