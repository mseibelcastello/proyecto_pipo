package com.proyecto.pipo.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.proyecto.pipo.repository.ProductoRepository;

// Comprueba el mapeo de la entidad contra la base de test (SQLite).
@SpringBootTest
@Transactional
class ProductoRepositoryTests {

	@Autowired
	private ProductoRepository repository;

	@Test
	void guardaYRecuperaConIdGenerado() {
		Producto guardado = repository.saveAndFlush(
				new Producto(null, "Empanada de carne", new BigDecimal("1800.50"), TipoProducto.EMPANADA));

		assertThat(guardado.getId()).isNotNull();
		Producto leido = repository.findById(guardado.getId()).orElseThrow();
		assertThat(leido.getNombre()).isEqualTo("Empanada de carne");
		assertThat(leido.getPrecio()).isEqualByComparingTo("1800.50");
		assertThat(leido.getTipo()).isEqualTo(TipoProducto.EMPANADA);
	}

	@Test
	void losIdsSonDistintos() {
		Producto a = repository.save(new Producto(null, "A", BigDecimal.ONE, TipoProducto.PIZZA));
		Producto b = repository.save(new Producto(null, "B", BigDecimal.ONE, TipoProducto.PIZZA));

		assertThat(a.getId()).isNotEqualTo(b.getId());
	}

	@Test
	void eliminaPorId() {
		Producto guardado = repository.save(new Producto(null, "A", BigDecimal.ONE, TipoProducto.PIZZA));

		repository.deleteById(guardado.getId());

		assertThat(repository.existsById(guardado.getId())).isFalse();
	}

}
