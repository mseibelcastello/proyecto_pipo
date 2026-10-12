# Pipo

Aplicación base construida con Spring Boot (generada con Spring Initializr). Por ahora contiene únicamente la estructura inicial del proyecto y su configuración.

## Stack y versiones

| Componente         | Valor                                   |
|--------------------|-----------------------------------------|
| Lenguaje           | Java 25                                 |
| Framework          | Spring Boot 4.1.1                       |
| Gestor de build    | Maven (vía Maven Wrapper, Maven 3.10.0) |
| Empaquetado        | JAR                                     |
| Group ID           | `com.proyecto`                          |
| Artifact ID        | `pipo`                                  |
| Versión            | `0.0.1-SNAPSHOT`                        |
| Paquete base       | `com.proyecto.pipo`                     |

## Dependencias

- `spring-boot-starter`: núcleo de Spring Boot (autoconfiguración, logging, YAML/properties).
- `spring-boot-starter-test` (scope `test`): JUnit, Mockito, AssertJ y utilidades de testing de Spring.

Plugins de build:

- `spring-boot-maven-plugin`: permite ejecutar la app con `spring-boot:run` y generar el JAR ejecutable.

## Requisitos previos

- JDK 25 instalado (`java -version` debe indicar 25).
- No hace falta instalar Maven: el proyecto incluye el wrapper (`mvnw` / `mvnw.cmd`), que descarga Maven 3.10.0 automáticamente la primera vez (requiere conexión a internet).

## Estructura del proyecto

```
proyecto_pipo/
├── .mvn/wrapper/maven-wrapper.properties   # Versión de Maven usada por el wrapper
├── mvnw, mvnw.cmd                          # Scripts del Maven Wrapper (Linux/macOS y Windows)
├── pom.xml                                 # Configuración de Maven y dependencias
└── src/
    ├── main/
    │   ├── java/com/proyecto/pipo/
    │   │   └── PipoApplication.java        # Clase principal (@SpringBootApplication)
    │   └── resources/
    │       └── application.properties      # Configuración de la aplicación
    └── test/
        └── java/com/proyecto/pipo/
            └── PipoApplicationTests.java   # Test de carga del contexto
```

## Configuración de la aplicación

Archivo: `src/main/resources/application.properties`

| Propiedad                 | Valor  | Descripción                  |
|---------------------------|--------|------------------------------|
| `spring.application.name` | `pipo` | Nombre de la aplicación      |

No hay configuradas aún bases de datos, puertos personalizados, perfiles ni variables de entorno; se usan los valores por defecto de Spring Boot.

## Cómo ejecutar

```bash
# Ejecutar la aplicación
./mvnw spring-boot:run

# Ejecutar los tests
./mvnw test

# Compilar y generar el JAR en target/
./mvnw clean package
java -jar target/pipo-0.0.1-SNAPSHOT.jar
```

En Windows usar `mvnw.cmd` en lugar de `./mvnw`.

## Control de versiones

- `.gitignore` excluye `target/`, `HELP.md`, `.mvn/wrapper/maven-wrapper.jar` y archivos de IDEs (IntelliJ, Eclipse/STS, NetBeans, VS Code).
- `.gitattributes` normaliza los finales de línea de los scripts del wrapper.
- Rama principal: `main`.

## Pendiente / notas

- Los metadatos del `pom.xml` (`name`, `description`, `url`, `licenses`, `developers`, `scm`) están vacíos y conviene completarlos.
- Agregar dependencias a medida que se necesiten (web, persistencia, etc.).
