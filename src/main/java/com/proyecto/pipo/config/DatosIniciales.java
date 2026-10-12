package com.proyecto.pipo.config;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import com.proyecto.pipo.model.Producto;
import com.proyecto.pipo.model.TipoProducto;
import com.proyecto.pipo.repository.ProductoRepository;

// Carga productos de ejemplo la primera vez, solo en el perfil "dev" (el perfil por defecto).
// Los tests y producción no lo activan.
@Profile("dev")
@Configuration
public class DatosIniciales {

	@Bean
	CommandLineRunner cargarProductos(ProductoRepository repository) {
		return args -> {
			if (repository.count() > 0) {
				return;
			}
			repository.saveAll(List.of(
					new Producto(null, "Muzzarella", new BigDecimal("9000"), TipoProducto.PIZZA),
					new Producto(null, "Napolitana", new BigDecimal("10500"), TipoProducto.PIZZA),
					new Producto(null, "Empanada de carne", new BigDecimal("1800"), TipoProducto.EMPANADA),
					new Producto(null, "Empanada de jamón y queso", new BigDecimal("1700"), TipoProducto.EMPANADA)));
		};
	}

}
