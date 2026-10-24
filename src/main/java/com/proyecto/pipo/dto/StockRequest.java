package com.proyecto.pipo.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

// Stock del día que llega desde el front: una cantidad por producto.
@Data
public class StockRequest {

	@Valid
	@NotNull(message = "La lista de stock es obligatoria")
	@Size(max = 1000, message = "La lista de stock es demasiado larga")
	private List<ItemStock> items;

	@Data
	public static class ItemStock {

		@NotNull(message = "El producto es obligatorio")
		private Long productoId;

		@NotNull(message = "La cantidad es obligatoria")
		@Min(value = 0, message = "La cantidad no puede ser negativa")
		@Max(value = 10000, message = "La cantidad no puede superar las 10000 unidades")
		private Integer cantidad;

	}

}
