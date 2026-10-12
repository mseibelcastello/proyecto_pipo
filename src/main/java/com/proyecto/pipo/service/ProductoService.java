package com.proyecto.pipo.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.proyecto.pipo.dto.ProductoRequest;
import com.proyecto.pipo.dto.ProductoResponse;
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

}
