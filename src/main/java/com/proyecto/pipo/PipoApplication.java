package com.proyecto.pipo;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class PipoApplication {

	public static void main(String[] args) {
		crearCarpetaDeLaBase();
		SpringApplication.run(PipoApplication.class, args);
	}

	// SQLite crea el archivo de la base pero no la carpeta que lo contiene: sin data/ la app
	// no arranca (SQLITE_CANTOPEN). Es la carpeta de spring.datasource.url (jdbc:sqlite:data/database.db).
	private static void crearCarpetaDeLaBase() {
		try {
			Files.createDirectories(Path.of("data"));
		} catch (IOException e) {
			throw new UncheckedIOException("No se pudo crear la carpeta data/ para la base de datos", e);
		}
	}

}
