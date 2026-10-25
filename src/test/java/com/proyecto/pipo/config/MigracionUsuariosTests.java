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

	@Test
	void v3ConservaLosUsuariosYAgregaMailYEstadoSinVerificar() throws Exception {
		String url = "jdbc:sqlite:" + Files.createFile(carpeta.resolve("v3.db")).toAbsolutePath();
		flyway(url, "2").migrate();
		try (Connection conexion = DriverManager.getConnection(url); Statement sentencia = conexion.createStatement()) {
			sentencia.execute("insert into usuario (username, password_hash, rol, estado) values ('admin', 'h1', 'ADMIN', 'ACTIVO')");
			sentencia.execute("insert into usuario (username, password_hash, rol, estado) values ('pendiente', 'h2', 'USUARIO', 'PENDIENTE')");
		}

		flyway(url, "3").migrate();

		Map<String, String> usuarios = new LinkedHashMap<>();
		try (Connection conexion = DriverManager.getConnection(url);
				Statement sentencia = conexion.createStatement();
				ResultSet filas = sentencia.executeQuery("select username, rol, estado, email from usuario order by id")) {
			while (filas.next()) {
				usuarios.put(filas.getString("username"),
						filas.getString("rol") + "/" + filas.getString("estado") + "/" + filas.getString("email"));
			}
		}
		assertThat(usuarios).containsExactly(
				Map.entry("admin", "ADMIN/ACTIVO/null"),
				Map.entry("pendiente", "USUARIO/PENDIENTE/null"));
	}

	@Test
	void v3AdmiteVariosUsuariosSinMailPeroNoDosConElMismo() throws Exception {
		String url = "jdbc:sqlite:" + Files.createFile(carpeta.resolve("mails.db")).toAbsolutePath();
		flyway(url, "3").migrate();

		try (Connection conexion = DriverManager.getConnection(url); Statement sentencia = conexion.createStatement()) {
			sentencia.execute("insert into usuario (username, password_hash, rol, estado) values ('a', 'h', 'ADMIN', 'ACTIVO')");
			sentencia.execute("insert into usuario (username, password_hash, rol, estado) values ('b', 'h', 'USUARIO', 'ACTIVO')");
			sentencia.execute("insert into usuario (username, email, password_hash, rol, estado) values ('c', 'x@y.com', 'h', 'USUARIO', 'SIN_VERIFICAR')");
			org.junit.jupiter.api.Assertions.assertThrows(java.sql.SQLException.class, () -> sentencia.execute(
					"insert into usuario (username, email, password_hash, rol, estado) values ('d', 'x@y.com', 'h', 'USUARIO', 'ACTIVO')"));
			org.junit.jupiter.api.Assertions.assertThrows(java.sql.SQLException.class, () -> sentencia.execute(
					"insert into usuario (username, password_hash, rol, estado) values ('e', 'h', 'USUARIO', 'BLOQUEADO')"));
		}
	}

	@Test
	void v3CreaLaTablaDeLinksYNoAdmiteDosConElMismoHash() throws Exception {
		String url = "jdbc:sqlite:" + Files.createFile(carpeta.resolve("tokens.db")).toAbsolutePath();
		flyway(url, "3").migrate();

		try (Connection conexion = DriverManager.getConnection(url); Statement sentencia = conexion.createStatement()) {
			sentencia.execute("insert into usuario (username, password_hash, rol, estado) values ('a', 'h', 'ADMIN', 'ACTIVO')");
			sentencia.execute("insert into token_usuario (usuario_id, tipo, hash, vence_en) values (1, 'VERIFICACION', 'abc', 1000)");
			org.junit.jupiter.api.Assertions.assertThrows(java.sql.SQLException.class, () -> sentencia.execute(
					"insert into token_usuario (usuario_id, tipo, hash, vence_en) values (1, 'RECUPERACION', 'abc', 1000)"));
			org.junit.jupiter.api.Assertions.assertThrows(java.sql.SQLException.class, () -> sentencia.execute(
					"insert into token_usuario (usuario_id, tipo, hash, vence_en) values (1, 'OTRO', 'def', 1000)"));
		}
	}

	@Test
	void v4AgregaLaVersionDeSesionEnCeroALosUsuariosQueYaExistian() throws Exception {
		String url = "jdbc:sqlite:" + Files.createFile(carpeta.resolve("version.db")).toAbsolutePath();
		flyway(url, "3").migrate();
		try (Connection conexion = DriverManager.getConnection(url); Statement sentencia = conexion.createStatement()) {
			sentencia.execute("insert into usuario (username, password_hash, rol, estado) values ('a', 'h', 'ADMIN', 'ACTIVO')");
		}

		flyway(url, "4").migrate();

		try (Connection conexion = DriverManager.getConnection(url);
				Statement sentencia = conexion.createStatement();
				ResultSet filas = sentencia.executeQuery("select version_sesion from usuario where username = 'a'")) {
			assertThat(filas.next()).isTrue();
			assertThat(filas.getInt(1)).isZero();
		}
	}

}
