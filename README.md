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
| Base de datos      | SQLite (archivo `data/database.db`) con Spring Data JPA / Hibernate 7 |
| Front              | Next.js 16 + React 19 + TypeScript (npm) |
| Node.js            | 24 LTS (mínimo 20.9), instalado con nvm |

## Dependencias

- `spring-boot-starter-webmvc`: Spring MVC + Tomcat embebido, para exponer la API REST.
- `spring-boot-starter-webmvc-test` (scope `test`): JUnit, Mockito, AssertJ y `MockMvc` para testear controllers.

- `spring-boot-starter-data-jpa`: JPA + Hibernate para persistir entidades.
- `sqlite-jdbc` (runtime): driver JDBC de SQLite.
- `hibernate-community-dialects`: aporta `SQLiteDialect`, que Hibernate no trae en su núcleo.

Plugins de build:

- `spring-boot-maven-plugin`: permite ejecutar la app con `spring-boot:run` y generar el JAR ejecutable.

## Requisitos previos

- JDK 25 instalado (`java -version` debe indicar 25).
- No hace falta instalar Maven: el proyecto incluye el wrapper (`mvnw` / `mvnw.cmd`), que descarga Maven 3.10.0 automáticamente la primera vez (requiere conexión a internet).

## Estructura del proyecto

```
proyecto_pipo/
├── frontend/                               # Front en Next.js (App Router, src/)
│   └── src/
│       ├── app/                            # Rutas y layouts
│       ├── components/                     # Componentes React reutilizables
│       ├── hooks/                          # Hooks personalizados
│       ├── lib/                            # Utilidades
│       ├── services/                       # Llamadas a la API (http://localhost:8080/api)
│       └── types/                          # Tipos TypeScript
├── .mvn/wrapper/maven-wrapper.properties   # Versión de Maven usada por el wrapper
├── mvnw, mvnw.cmd                          # Scripts del Maven Wrapper (Linux/macOS y Windows)
├── pom.xml                                 # Configuración de Maven y dependencias
└── src/
    ├── main/
    │   ├── java/com/proyecto/pipo/
    │   │   ├── PipoApplication.java        # Clase principal (@SpringBootApplication)
    │   │   ├── controller/                 # C: endpoints REST (/api/**)
    │   │   │   └── PingController.java     # GET /api/ping -> {"status":"ok"}
    │   │   ├── service/                    # Lógica de negocio (pendiente)
    │   │   ├── model/                      # M: entidades y DTOs (pendiente)
    │   │   └── config/
    │   │       └── CorsConfig.java         # CORS para el front en React
    │   └── resources/
    │       └── application.properties      # Configuración de la aplicación
    └── test/
        └── java/com/proyecto/pipo/
            ├── PipoApplicationTests.java   # Test de carga del contexto
            └── controller/
                └── PingControllerTests.java
```

## Configuración de la aplicación

Archivo: `src/main/resources/application.properties`

| Propiedad                 | Valor  | Descripción                  |
|---------------------------|--------|------------------------------|
| `spring.application.name` | `pipo` | Nombre de la aplicación      |
| `pipo.cors.allowed-origins` | `http://localhost:3000` | Origen(es) del front React autorizados por CORS (Next.js) |

| `spring.datasource.url` | `jdbc:sqlite:data/database.db` | Archivo de la base (se crea solo en `data/`, relativo a donde se ejecuta la app) |
| `spring.datasource.driver-class-name` | `org.sqlite.JDBC` | Driver de SQLite |
| `spring.jpa.database-platform` | `SQLiteDialect` | Dialecto de Hibernate para SQLite |
| `spring.jpa.hibernate.ddl-auto` | `update` | Hibernate crea/actualiza las tablas según las entidades (cómodo para aprender; en producción se usan migraciones) |
| `spring.jpa.show-sql` | `true` | Muestra en consola el SQL que se ejecuta |

No hay configurados aún puertos personalizados, perfiles ni variables de entorno; se usan los valores por defecto de Spring Boot.

**Base de datos:** el archivo `data/database.db` es local y no se versiona (está en `.gitignore`). Para inspeccionarlo: `sqlite3 data/database.db` o DB Browser for SQLite. SQLite tiene poca concurrencia y soporta pocos `ALTER TABLE`; si el proyecto crece se puede migrar a PostgreSQL cambiando la configuración.

## Arquitectura (MVC)

- **Modelo** (`model/`, `service/`): sin entidades todavía.
- **Controlador** (`controller/`): API REST que devuelve JSON bajo `/api`.
- **Vista**: front en Next.js (React) dentro de `frontend/`, como aplicación aparte que consume la API. El backend permite CORS desde `pipo.cors.allowed-origins`.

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

La API queda en `http://localhost:8080`; probar con `curl http://localhost:8080/api/ping`.

### Front (Next.js)

Requiere Node 20.9 o superior (ver `node -v`; con nvm: `nvm install --lts`).

```bash
cd frontend
npm install      # solo la primera vez
npm run dev      # http://localhost:3000
npm run build    # build de producción
npm run lint
```

Levantar también el backend para que el front pueda consumir la API.

En Windows usar `mvnw.cmd` en lugar de `./mvnw`.

## Control de versiones

- `.gitignore` excluye `target/`, `data/` y `*.db`, `HELP.md`, `.mvn/wrapper/maven-wrapper.jar` y archivos de IDEs (IntelliJ, Eclipse/STS, NetBeans, VS Code).
- `.gitattributes` normaliza los finales de línea de los scripts del wrapper.
- Rama principal: `main`.

## Pendiente / notas

- Los metadatos del `pom.xml` (`name`, `description`, `url`, `licenses`, `developers`, `scm`) están vacíos y conviene completarlos.
- Definir las entidades (empezando por `Producto`).
- Conectar el front con la API (`/api/ping`) y definir las pantallas.
