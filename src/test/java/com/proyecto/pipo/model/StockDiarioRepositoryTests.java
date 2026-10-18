package com.proyecto.pipo.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.proyecto.pipo.repository.ProductoRepository;
import com.proyecto.pipo.repository.StockDiarioRepository;

import jakarta.persistence.EntityManager;

// Comprueba el mapeo de StockDiario y el descuento atómico contra la base de test (SQLite).
@SpringBootTest
@Transactional
class StockDiarioRepositoryTests {

	private static final LocalDate HOY = LocalDate.of(2026, 10, 17);

	@Autowired
	private StockDiarioRepository repository;

	@Autowired
	private ProductoRepository productoRepository;

	@Autowired
	private EntityManager entityManager;

	private Producto muzzarella;

	@BeforeEach
	void producto() {
		muzzarella = productoRepository
				.save(new Producto(null, "Muzzarella", new BigDecimal("9000"), TipoProducto.PIZZA));
	}

	// El descuento es una sentencia SQL directa: hay que vaciar la caché para leer el valor real.
	private int disponible() {
		entityManager.clear();
		return repository.findByFecha(HOY).get(0).getCantidadDisponible();
	}

	@Test
	void guardaYBuscaPorFecha() {
		repository.saveAndFlush(new StockDiario(null, muzzarella, HOY, 20, 20));
		repository.saveAndFlush(new StockDiario(null, muzzarella, HOY.minusDays(1), 10, 0));

		assertThat(repository.findByFecha(HOY)).hasSize(1);
		assertThat(repository.findByFecha(HOY).get(0).getCantidadInicial()).isEqualTo(20);
	}

	@Test
	void noPermiteDosFilasDelMismoProductoEnElMismoDia() {
		repository.saveAndFlush(new StockDiario(null, muzzarella, HOY, 20, 20));

		assertThatThrownBy(() -> repository.saveAndFlush(new StockDiario(null, muzzarella, HOY, 5, 5)))
				.isInstanceOf(RuntimeException.class);
	}

	@Test
	void descontarRestaLaCantidad() {
		repository.saveAndFlush(new StockDiario(null, muzzarella, HOY, 20, 20));

		int filas = repository.descontar(muzzarella.getId(), HOY, 6);

		assertThat(filas).isEqualTo(1);
		assertThat(disponible()).isEqualTo(14);
	}

	@Test
	void descontarPermiteLlegarExactamenteACero() {
		repository.saveAndFlush(new StockDiario(null, muzzarella, HOY, 5, 5));

		assertThat(repository.descontar(muzzarella.getId(), HOY, 5)).isEqualTo(1);
		assertThat(disponible()).isZero();
	}

	@Test
	void descontarNoBajaDeCero() {
		repository.saveAndFlush(new StockDiario(null, muzzarella, HOY, 5, 5));

		int filas = repository.descontar(muzzarella.getId(), HOY, 6);

		assertThat(filas).isZero();
		assertThat(disponible()).isEqualTo(5);
	}

	@Test
	void descontarNoHaceNadaSiNoHayStockDeEseDia() {
		assertThat(repository.descontar(muzzarella.getId(), HOY, 1)).isZero();
	}

	@Test
	void encuentraElDiaAnteriorMasReciente() {
		repository.saveAndFlush(new StockDiario(null, muzzarella, HOY.minusDays(5), 8, 8));
		repository.saveAndFlush(new StockDiario(null, muzzarella, HOY.minusDays(2), 12, 12));
		repository.saveAndFlush(new StockDiario(null, muzzarella, HOY, 20, 20));

		assertThat(repository.findFirstByFechaBeforeOrderByFechaDesc(HOY))
				.get().extracting(StockDiario::getFecha).isEqualTo(HOY.minusDays(2));
	}

	@Test
	void borraElStockDeUnProducto() {
		repository.saveAndFlush(new StockDiario(null, muzzarella, HOY, 20, 20));

		repository.deleteByProductoId(muzzarella.getId());

		assertThat(repository.findByFecha(HOY)).isEmpty();
	}

}
