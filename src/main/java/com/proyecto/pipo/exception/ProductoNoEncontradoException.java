package com.proyecto.pipo.exception;

public class ProductoNoEncontradoException extends RuntimeException {

	public ProductoNoEncontradoException(Long id) {
		super("No existe el producto " + id);
	}

}
