package dev.tramia;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;

class ExpedientesApplicationTests extends IntegracionTest {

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

    assertThat(tablas).contains("flyway_schema_history", "procedimiento", "provincia");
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
