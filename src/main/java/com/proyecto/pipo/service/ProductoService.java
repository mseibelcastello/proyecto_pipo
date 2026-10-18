package com.proyecto.pipo.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.proyecto.pipo.dto.ProductoRequest;
import com.proyecto.pipo.dto.ProductoResponse;
import com.proyecto.pipo.exception.ProductoNoEncontradoException;
import com.proyecto.pipo.model.Producto;
import com.proyecto.pipo.repository.ProductoRepository;
import com.proyecto.pipo.repository.StockDiarioRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

// Los logs registran solo ids y tipos: el nombre lo escribe el usuario y podría traer saltos de
// línea para falsificar entradas del log.
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductoService {

	private final ProductoRepository repository;
	private final StockDiarioRepository stockRepository;

	public List<ProductoResponse> listar() {
		return repository.findAll().stream().map(ProductoResponse::de).toList();
	}

	public ProductoResponse crear(ProductoRequest datos) {
		Producto producto = new Producto(null, datos.getNombre().trim(), datos.getPrecio(), datos.getTipo());
		Producto guardado = repository.save(producto);
		log.info("Producto creado id={} tipo={}", guardado.getId(), guardado.getTipo());
		return ProductoResponse.de(guardado);
	}

	public ProductoResponse actualizar(Long id, ProductoRequest datos) {
		Producto producto = repository.findById(id).orElseThrow(() -> new ProductoNoEncontradoException(id));
		producto.setNombre(datos.getNombre().trim());
		producto.setPrecio(datos.getPrecio());
		producto.setTipo(datos.getTipo());
		Producto guardado = repository.save(producto);
		log.info("Producto actualizado id={} tipo={}", guardado.getId(), guardado.getTipo());
		return ProductoResponse.de(guardado);
	}

	// También borra su stock: una fila de stock no puede quedar apuntando a un producto que no existe.
	@Transactional
	public void eliminar(Long id) {
		if (!repository.existsById(id)) {
			throw new ProductoNoEncontradoException(id);
		}
		stockRepository.deleteByProductoId(id);
		repository.deleteById(id);
		log.info("Producto eliminado id={}", id);
	}

}
