# syntax=docker/dockerfile:1
# Backend Spring Boot. La compilación ocurre acá adentro: la imagen final trae solo el JRE y el JAR.

FROM eclipse-temurin:25-jdk AS build
WORKDIR /build
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN --mount=type=cache,target=/root/.m2 ./mvnw -q -B dependency:go-offline
COPY src src
# Los tests corren aparte (CI), no al armar la imagen.
RUN --mount=type=cache,target=/root/.m2 ./mvnw -q -B package -DskipTests \
    && cp target/pipo-*.jar app.jar

FROM eclipse-temurin:25-jre
RUN useradd --system --uid 10001 --home-dir /app pipo \
    && mkdir -p /app/data /app/logs \
    && chown -R pipo /app
WORKDIR /app
COPY --from=build --chown=pipo /build/app.jar app.jar
USER pipo
# data/ (base SQLite) y logs/ van en volúmenes: ver docker-compose.yml.
ENV SPRING_PROFILES_ACTIVE=prod \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70"
EXPOSE 8080
# Sin curl en la imagen: alcanza con que el puerto acepte conexiones (la API exige sesión, /api/ping da 401).
HEALTHCHECK --interval=15s --timeout=3s --start-period=60s --retries=5 \
    CMD bash -c 'exec 3<>/dev/tcp/127.0.0.1/8080' || exit 1
ENTRYPOINT ["java", "-jar", "app.jar"]
