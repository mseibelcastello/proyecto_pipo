package com.proyecto.pipo.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.proyecto.pipo.dto.ProductoRequest;
import com.proyecto.pipo.model.Producto;
import com.proyecto.pipo.repository.ProductoRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ProductoService {

	private final ProductoRepository repository;

	public List<Producto> listar() {
		return repository.findAll();
	}

	public Producto crear(ProductoRequest datos) {
		return repository.save(new Producto(null, datos.getNombre().trim(), datos.getPrecio(), datos.getTipo()));
	}

}
