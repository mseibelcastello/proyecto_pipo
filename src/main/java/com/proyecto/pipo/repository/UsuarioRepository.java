package com.proyecto.pipo.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.proyecto.pipo.model.EstadoUsuario;
import com.proyecto.pipo.model.Usuario;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

	Optional<Usuario> findByUsername(String username);

	Optional<Usuario> findByEmail(String email);

	long countByEstado(EstadoUsuario estado);

	// Sube la versión solo si sigue siendo la del token que pidió cerrar: así un token viejo no cierra la sesión
	// vigente. Devuelve las filas cambiadas (0 o 1).
	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("update Usuario u set u.versionSesion = u.versionSesion + 1 where u.username = :username and u.versionSesion = :version")
	int cerrarSesiones(@Param("username") String username, @Param("version") int version);

}
