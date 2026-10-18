package com.proyecto.pipo.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.proyecto.pipo.dto.StockRequest;
import com.proyecto.pipo.dto.StockResponse;
import com.proyecto.pipo.service.StockService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// El stock es siempre el de hoy: la fecha la pone el servicio, no el cliente.
@RestController
@RequestMapping("/api/stock")
@RequiredArgsConstructor
public class StockController {

	private final StockService service;

	// Todos los productos con su cantidad de hoy (0 si todavía no se cargó).
	@GetMapping
	public List<StockResponse> obtener() {
		return service.obtenerDeHoy();
	}

	// Carga o corrige el stock de hoy. Manda la lista completa de {productoId, cantidad}.
	@PutMapping
	public List<StockResponse> guardar(@Valid @RequestBody StockRequest datos) {
		return service.guardarDeHoy(datos);
	}

	// Copia al día de hoy las cantidades del último día que tenga stock cargado.
	@PostMapping("/copiar-ayer")
	public List<StockResponse> copiarAyer() {
		return service.copiarAyerAHoy();
	}

}
