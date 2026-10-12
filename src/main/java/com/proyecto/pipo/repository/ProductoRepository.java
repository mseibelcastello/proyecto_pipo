package com.proyecto.pipo.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.proyecto.pipo.model.Producto;

public interface ProductoRepository extends JpaRepository<Producto, Long> {

}
