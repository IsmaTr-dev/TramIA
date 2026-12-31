package dev.tramia;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.MountableFile;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ExpedientesApplicationTests {

  // El mismo script de inicialización que usa Compose: los tests ven los permisos reales
  @Container
  static final PostgreSQLContainer postgres =
      new PostgreSQLContainer("postgres:18")
          .withDatabaseName("tramia")
          .withEnv("EXPEDIENTES_DB_PASSWORD", "test-expedientes")
          .withEnv("IA_DB_PASSWORD", "test-ia")
          .withCopyFileToContainer(
              MountableFile.forHostPath("../db/init/01-esquemas.sh", 0755),
              "/docker-entrypoint-initdb.d/01-esquemas.sh");

  @DynamicPropertySource
  static void baseDeDatos(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", postgres::getJdbcUrl);
    registry.add("spring.datasource.username", () -> "expedientes");
    registry.add("spring.datasource.password", () -> "test-expedientes");
  }

  @LocalServerPort int puerto;

  @Autowired JdbcTemplate jdbc;

  @Test
  void laComprobacionDeSaludRespondeUp() throws IOException, InterruptedException {
    var respuesta = pedir("/actuator/health");

    assertThat(respuesta.statusCode()).isEqualTo(200);
    assertThat(respuesta.body()).contains("\"status\":\"UP\"");
  }

  @Test
  void flywayTrabajaEnElEsquemaExpedientes() {
    var tablas =
        jdbc.queryForList(
            "select tablename from pg_tables where schemaname = 'expedientes'", String.class);

    assertThat(tablas).containsExactly("flyway_schema_history");
  }

  @Test
  void publicaElContratoOpenApiYSwaggerUi() throws IOException, InterruptedException {
    var contrato = pedir("/v3/api-docs");
    var interfaz = pedir("/swagger-ui/index.html");

    assertThat(contrato.statusCode()).isEqualTo(200);
    assertThat(contrato.body()).contains("\"openapi\"", "TramIA");
    assertThat(interfaz.statusCode()).isEqualTo(200);
    assertThat(interfaz.body()).contains("Swagger UI");
  }

  private HttpResponse<String> pedir(String ruta) throws IOException, InterruptedException {
    var peticion = HttpRequest.newBuilder(URI.create("http://localhost:" + puerto + ruta)).build();
    try (var cliente = HttpClient.newHttpClient()) {
      return cliente.send(peticion, HttpResponse.BodyHandlers.ofString());
    }
  }
}
