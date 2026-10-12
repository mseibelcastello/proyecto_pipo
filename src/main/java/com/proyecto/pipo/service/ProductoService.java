package com.proyecto.pipo.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.proyecto.pipo.dto.ProductoRequest;
import com.proyecto.pipo.dto.ProductoResponse;
import com.proyecto.pipo.exception.ProductoNoEncontradoException;
import com.proyecto.pipo.model.Producto;
import com.proyecto.pipo.repository.ProductoRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ProductoService {

	private final ProductoRepository repository;

	public List<ProductoResponse> listar() {
		return repository.findAll().stream().map(ProductoResponse::de).toList();
	}

	public ProductoResponse crear(ProductoRequest datos) {
		Producto producto = new Producto(null, datos.getNombre().trim(), datos.getPrecio(), datos.getTipo());
		return ProductoResponse.de(repository.save(producto));
	}

	public ProductoResponse actualizar(Long id, ProductoRequest datos) {
		Producto producto = repository.findById(id).orElseThrow(() -> new ProductoNoEncontradoException(id));
		producto.setNombre(datos.getNombre().trim());
		producto.setPrecio(datos.getPrecio());
		producto.setTipo(datos.getTipo());
		return ProductoResponse.de(repository.save(producto));
	}

	public void eliminar(Long id) {
		if (!repository.existsById(id)) {
			throw new ProductoNoEncontradoException(id);
		}
		repository.deleteById(id);
	}

}
