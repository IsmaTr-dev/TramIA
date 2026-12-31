FROM eclipse-temurin:25-jdk AS build
WORKDIR /app
COPY .mvn .mvn
COPY mvnw pom.xml ./
COPY src ./src
# Los tests se ejecutan fuera de la imagen: necesitan Docker para Testcontainers
RUN --mount=type=cache,target=/root/.m2 ./mvnw -q -B package -DskipTests

FROM eclipse-temurin:25-jre
WORKDIR /app
# El directorio de documentos debe existir con su dueño antes de montar el volumen
RUN useradd --system app && mkdir -p /data/documentos && chown app /data/documentos
COPY --from=build /app/target/expedientes-service-*.jar app.jar
USER app
EXPOSE 8080
CMD ["java", "-jar", "app.jar"]
