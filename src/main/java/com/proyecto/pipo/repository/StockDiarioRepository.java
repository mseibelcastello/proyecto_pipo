package com.proyecto.pipo.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.proyecto.pipo.model.StockDiario;

public interface StockDiarioRepository extends JpaRepository<StockDiario, Long> {

	List<StockDiario> findByFecha(LocalDate fecha);

	// Alguna fila del día más reciente anterior a la fecha (sirve para saber de qué día copiar).
	Optional<StockDiario> findFirstByFechaBeforeOrderByFechaDesc(LocalDate fecha);

	void deleteByProductoId(Long productoId);

	// Resta en una sola sentencia y solo si alcanza: dos pedidos a la vez no pueden dejar el stock
	// en negativo. Devuelve cuántas filas cambió (0 = no había stock suficiente).
	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("update StockDiario s set s.cantidadDisponible = s.cantidadDisponible - :cantidad "
			+ "where s.producto.id = :productoId and s.fecha = :fecha and s.cantidadDisponible >= :cantidad")
	int descontar(@Param("productoId") Long productoId, @Param("fecha") LocalDate fecha,
			@Param("cantidad") int cantidad);

}
