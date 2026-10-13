package com.proyecto.pipo.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import com.proyecto.pipo.model.Producto;
import com.proyecto.pipo.model.TipoProducto;

class ProductoResponseTests {

	@Test
	void copiaLosCamposDeLaEntidad() {
		Producto producto = new Producto(3L, "Napolitana", new BigDecimal("10500"), TipoProducto.PIZZA);

		ProductoResponse respuesta = ProductoResponse.de(producto);

		assertThat(respuesta.id()).isEqualTo(3L);
		assertThat(respuesta.nombre()).isEqualTo("Napolitana");
		assertThat(respuesta.precio()).isEqualByComparingTo("10500");
		assertThat(respuesta.tipo()).isEqualTo(TipoProducto.PIZZA);
	}

}
