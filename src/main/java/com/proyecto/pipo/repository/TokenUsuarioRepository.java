package com.proyecto.pipo.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.proyecto.pipo.model.TipoToken;
import com.proyecto.pipo.model.TokenUsuario;

public interface TokenUsuarioRepository extends JpaRepository<TokenUsuario, Long> {

	Optional<TokenUsuario> findByHashAndTipo(String hash, TipoToken tipo);

	List<TokenUsuario> findByTipo(TipoToken tipo);

	List<TokenUsuario> findByTipoAndVenceEnBefore(TipoToken tipo, long ahora);

	void deleteByUsuarioId(Long usuarioId);

	void deleteByUsuarioIdAndTipo(Long usuarioId, TipoToken tipo);

}
