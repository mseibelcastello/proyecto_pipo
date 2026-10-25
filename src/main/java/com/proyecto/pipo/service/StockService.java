package com.proyecto.pipo.service;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.proyecto.pipo.dto.StockRequest;
import com.proyecto.pipo.dto.StockResponse;
import com.proyecto.pipo.exception.CantidadInferiorAVendidoException;
import com.proyecto.pipo.exception.ProductoNoEncontradoException;
import com.proyecto.pipo.exception.SinStockPrevioException;
import com.proyecto.pipo.exception.StockInsuficienteException;
import com.proyecto.pipo.model.Producto;
import com.proyecto.pipo.model.StockDiario;
import com.proyecto.pipo.repository.ProductoRepository;
import com.proyecto.pipo.repository.StockDiarioRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

// El stock del día es una cantidad por producto. Las fechas las pone el servidor, no el cliente.
@Slf4j
@Service
@RequiredArgsConstructor
public class StockService {

	private final StockDiarioRepository stockRepository;
	private final ProductoRepository productoRepository;

	// Todos los productos, con su cantidad de hoy (0 si todavía no se cargó).
	@Transactional(readOnly = true)
	public List<StockResponse> obtenerDeHoy() {
		return armar(LocalDate.now());
	}

	@Transactional
	public List<StockResponse> guardarDeHoy(StockRequest datos) {
		Map<Long, Integer> cantidades = new HashMap<>();
		datos.getItems().forEach(item -> cantidades.put(item.getProductoId(), item.getCantidad()));
		LocalDate hoy = LocalDate.now();
		aplicar(hoy, cantidades);
		log.info("Stock cargado para {} ({} productos)", hoy, cantidades.size());
		return armar(hoy);
	}

	// Copia al día de hoy las cantidades iniciales del último día anterior que tenga stock.
	@Transactional
	public List<StockResponse> copiarAyerAHoy() {
		LocalDate hoy = LocalDate.now();
		LocalDate origen = stockRepository.findFirstByFechaBeforeOrderByFechaDesc(hoy)
				.orElseThrow(SinStockPrevioException::new).getFecha();

		Map<Long, Integer> cantidades = new HashMap<>();
		stockRepository.findByFecha(origen)
				.forEach(stock -> cantidades.put(stock.getProducto().getId(), stock.getCantidadInicial()));
		aplicar(hoy, cantidades);
		log.info("Stock de {} copiado a {}", origen, hoy);
		return armar(hoy);
	}

	// Lo usarán los pedidos. Si no alcanza, lanza StockInsuficienteException y la transacción
	// del pedido se deshace entera.
	@Transactional
	public void descontar(Long productoId, LocalDate fecha, int cantidad) {
		if (stockRepository.descontar(productoId, fecha, cantidad) == 0) {
			throw new StockInsuficienteException(productoId);
		}
	}

	// Fija la cantidad inicial de cada producto sin perder lo ya vendido ese día:
	// disponible = nueva inicial - vendido. Si algo falla no se guarda nada (transacción).
	private void aplicar(LocalDate fecha, Map<Long, Integer> cantidades) {
		Map<Long, Producto> productos = new HashMap<>();
		productoRepository.findAllById(cantidades.keySet()).forEach(p -> productos.put(p.getId(), p));

		Map<Long, StockDiario> existentes = new HashMap<>();
		stockRepository.findByFecha(fecha).forEach(s -> existentes.put(s.getProducto().getId(), s));

		cantidades.forEach((productoId, cantidad) -> {
			Producto producto = productos.get(productoId);
			if (producto == null) {
				throw new ProductoNoEncontradoException(productoId);
			}

			StockDiario stock = existentes.getOrDefault(productoId, new StockDiario(null, producto, fecha, 0, 0));
			int vendido = stock.getCantidadInicial() - stock.getCantidadDisponible();
			if (cantidad < vendido) {
				throw new CantidadInferiorAVendidoException(productoId, vendido);
			}

			stock.setCantidadInicial(cantidad);
			stock.setCantidadDisponible(cantidad - vendido);
			stockRepository.save(stock);
		});
	}

	private List<StockResponse> armar(LocalDate fecha) {
		Map<Long, StockDiario> stocks = new HashMap<>();
		stockRepository.findByFecha(fecha).forEach(s -> stocks.put(s.getProducto().getId(), s));

		return productoRepository.findAll().stream()
				.map(producto -> StockResponse.de(producto, stocks.get(producto.getId()), fecha))
				.toList();
	}

}
