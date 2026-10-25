package com.proyecto.pipo.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;

import com.proyecto.pipo.repository.ProductoRepository;

// Comprueba las restricciones de la tabla `producto` en la base, no en el DTO: los INSERT se hacen
// con SQL directo para saltear tanto la validación como las comprobaciones de Hibernate.
//
// Spring no traduce los errores de SQLite a DataIntegrityViolationException (los entrega como
// excepciones "sin categoría"), así que se comprueba DataAccessException y el mensaje de la restricción.
//
// Importante: SQLite impone NOT NULL y el CHECK del tipo, pero NO impone la longitud del varchar
// ni los decimales del numeric. Esos límites los garantiza ProductoRequest, no la base.
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE) // usa SQLite, no H2
class RestriccionesProductoTests {

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private ProductoRepository repository;

	@ParameterizedTest
	@CsvSource(nullValues = "NULL", value = {
			"NULL, 100, PIZZA, nombre",
			"Muzzarella, NULL, PIZZA, precio",
			"Muzzarella, 100, NULL, tipo",
	})
	void noAceptaNulosEnNombrePrecioNiTipo(String nombre, BigDecimal precio, String tipo, String columna) {
		assertThatThrownBy(() -> jdbc.update(
				"insert into producto (nombre, precio, tipo) values (?, ?, ?)", nombre, precio, tipo))
				.isInstanceOf(DataAccessException.class)
				.hasMessageContaining("NOT NULL constraint failed: producto." + columna);
	}

	@Test
	void soloAceptaLosTiposDelEnum() {
		assertThatThrownBy(() -> jdbc.update(
				"insert into producto (nombre, precio, tipo) values ('Helado', 100, 'HELADO')"))
				.isInstanceOf(DataAccessException.class)
				.hasMessageContaining("CHECK constraint failed");

		jdbc.update("insert into producto (nombre, precio, tipo) values ('Muzzarella', 100, 'PIZZA')");
		jdbc.update("insert into producto (nombre, precio, tipo) values ('Carne', 100, 'EMPANADA')");
		assertThat(repository.count()).isEqualTo(2);
	}

	@Test
	void jpaTambienRechazaCamposNulos() {
		assertThatThrownBy(() -> repository.saveAndFlush(new Producto(null, null, BigDecimal.TEN, TipoProducto.PIZZA)))
				.isInstanceOf(DataAccessException.class)
				.hasMessageContaining("NOT NULL constraint failed: producto.nombre");
	}

	@Test
	void guardaYDevuelveUnNombreDe100Caracteres() {
		Producto guardado = repository.saveAndFlush(
				new Producto(null, "a".repeat(100), new BigDecimal("1234.50"), TipoProducto.PIZZA));

		Producto leido = repository.findById(guardado.getId()).orElseThrow();

		assertThat(leido.getNombre()).hasSize(100);
		assertThat(leido.getPrecio()).isEqualByComparingTo("1234.50");
	}

	@Test
	void elEsquemaDeclaraLosLimitesDeLasColumnas() {
		String esquema = jdbc.queryForObject("select sql from sqlite_master where name = 'producto'", String.class);

		assertThat(esquema)
				.containsIgnoringCase("nombre varchar(100) not null")
				.containsIgnoringCase("precio numeric(12,2) not null")
				.containsIgnoringCase("tipo varchar(255) not null");
	}

}
