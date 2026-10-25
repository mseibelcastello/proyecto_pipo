package com.proyecto.pipo.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.Map;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

// V2 cambia la tabla de usuarios con datos reales adentro: se prueba partiendo de una base en V1 con
// usuarios viejos (roles que ya no existen) y migrando a V2.
class MigracionUsuariosTests {

	@TempDir
	Path carpeta;

	private Flyway flyway(String url, String version) {
		return Flyway.configure().dataSource(url, null, null).target(version).load();
	}

	@Test
	void losUsuariosViejosSiguenEntrandoYLosRolesQueDesaparecenPasanAUsuario() throws Exception {
		String url = "jdbc:sqlite:" + Files.createFile(carpeta.resolve("migracion.db")).toAbsolutePath();
		flyway(url, "1").migrate();
		try (Connection conexion = DriverManager.getConnection(url); Statement sentencia = conexion.createStatement()) {
			sentencia.execute("insert into usuario (username, password_hash, rol) values ('admin', 'h1', 'ADMIN')");
			sentencia.execute("insert into usuario (username, password_hash, rol) values ('duenia', 'h2', 'DUENIO')");
			sentencia.execute("insert into usuario (username, password_hash, rol) values ('cocinero', 'h3', 'COCINA')");
		}

		flyway(url, "2").migrate();

		Map<String, String> roles = new LinkedHashMap<>();
		try (Connection conexion = DriverManager.getConnection(url);
				Statement sentencia = conexion.createStatement();
				ResultSet filas = sentencia.executeQuery("select username, rol, estado, password_hash from usuario order by id")) {
			while (filas.next()) {
				roles.put(filas.getString("username"), filas.getString("rol") + "/" + filas.getString("estado"));
				assertThat(filas.getString("password_hash")).startsWith("h");
			}
		}
		assertThat(roles).containsExactly(
				Map.entry("admin", "ADMIN/ACTIVO"),
				Map.entry("duenia", "USUARIO/ACTIVO"),
				Map.entry("cocinero", "USUARIO/ACTIVO"));
	}

	@Test
	void despuesDeMigrarLaBaseRechazaRolesYEstadosInvalidosYNombresRepetidos() throws Exception {
		String url = "jdbc:sqlite:" + Files.createFile(carpeta.resolve("restricciones.db")).toAbsolutePath();
		flyway(url, "2").migrate();

		try (Connection conexion = DriverManager.getConnection(url); Statement sentencia = conexion.createStatement()) {
			sentencia.execute("insert into usuario (username, password_hash, rol, estado) values ('ana', 'h', 'ADMIN', 'ACTIVO')");
			org.junit.jupiter.api.Assertions.assertAll(
					() -> org.junit.jupiter.api.Assertions.assertThrows(java.sql.SQLException.class, () -> sentencia.execute(
							"insert into usuario (username, password_hash, rol, estado) values ('b', 'h', 'COCINA', 'ACTIVO')")),
					() -> org.junit.jupiter.api.Assertions.assertThrows(java.sql.SQLException.class, () -> sentencia.execute(
							"insert into usuario (username, password_hash, rol, estado) values ('c', 'h', 'ADMIN', 'BLOQUEADO')")),
					() -> org.junit.jupiter.api.Assertions.assertThrows(java.sql.SQLException.class, () -> sentencia.execute(
							"insert into usuario (username, password_hash, rol, estado) values ('ana', 'h', 'ADMIN', 'ACTIVO')")));
		}
	}

}
