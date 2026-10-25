package com.proyecto.pipo.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.proyecto.pipo.model.TipoToken;
import com.proyecto.pipo.model.TokenUsuario;

public interface TokenUsuarioRepository extends JpaRepository<TokenUsuario, Long> {

	Optional<TokenUsuario> findByHashAndTipo(String hash, TipoToken tipo);

	List<TokenUsuario> findByTipo(TipoToken tipo);

	List<TokenUsuario> findByTipoAndVenceEnBefore(TipoToken tipo, long ahora);

	// Borra el link por su hash y dice cuántas filas borró: si dos pedidos lo usan a la vez, solo uno obtiene 1.
	@Modifying(flushAutomatically = true)
	@Query("delete from TokenUsuario t where t.hash = :hash")
	int borrarPorHash(@Param("hash") String hash);

	void deleteByUsuarioId(Long usuarioId);

	void deleteByUsuarioIdAndTipo(Long usuarioId, TipoToken tipo);

}
