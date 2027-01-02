package dev.tramia;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import tools.jackson.databind.JsonNode;

/** El contrato guardado en el repo es el que publica el servicio. De él se generan los clientes. */
class ContratoTest extends ApiTest {

  private static final Path CONTRATO = Path.of("../contrato/expedientes.json");

  @Test
  void elContratoVersionadoEsElQueSePublica() throws IOException {
    var publicado = new String(contrato().cuerpo(), StandardCharsets.UTF_8) + "\n";
    if (Boolean.getBoolean("contrato.actualizar")) {
      Files.createDirectories(CONTRATO.getParent());
      Files.writeString(CONTRATO, publicado);
    }

    assertThat(publicado)
        .as(
            "Actualízalo con ./mvnw test -Dtest=ContratoTest -Dcontrato.actualizar=true y"
                + " regenera los clientes con scripts/generar-clientes.sh")
        .isEqualTo(Files.readString(CONTRATO));
  }

  @Test
  void todaEscrituraExigeLaClaveDeIdempotenciaYNingunaPideElActor() {
    var escrituras = new ArrayList<String>();
    contrato()
        .json()
        .path("paths")
        .forEachEntry((ruta, operaciones) ->
            operaciones.forEachEntry((metodo, operacion) -> {
              var cabeceras = new ArrayList<String>();
              operacion.path("parameters").forEach(p -> cabeceras.add(p.path("name").asString()));
              assertThat(cabeceras).doesNotContain("actor");
              if (!metodo.equals("get")) {
                escrituras.add(ruta);
                assertThat(cabeceras).as(ruta).contains("Idempotency-Key");
              }
            }));
    assertThat(escrituras).hasSize(5);
  }

  /** Si no se declaran así, los clientes generados fallan al leer un nulo. */
  @Test
  void losCamposQuePuedenVenirVaciosAdmitenNulo() {
    var esquemas = contrato().json().path("components").path("schemas");
    var nulos =
        Map.of(
            "ResultadoOperacion", List.of("documentoId"),
            "DatosInteresado", List.of("piso", "letra", "telefono"),
            "FaseRecorrida", List.of("cerradaEn", "cerradaPor"),
            "DefinicionFase", List.of("formulario"),
            "EventoConsulta", List.of("antes", "despues", "aprobacionId"));

    nulos.forEach((esquema, campos) ->
        campos.forEach(campo -> {
          var tipo = esquemas.path(esquema).path("properties").path(campo).path("type");
          assertThat(textos(tipo)).as(esquema + "." + campo).contains("null");
          assertThat(textos(esquemas.path(esquema).path("required"))).doesNotContain(campo);
        }));
    assertThat(textos(esquemas.path("ResultadoOperacion").path("required")))
        .contains("expedienteId", "numero", "fase", "version");
  }

  private Respuesta contrato() {
    return pedir(HttpMethod.GET, "/v3/api-docs", null, null, Map.of());
  }

  private static List<String> textos(JsonNode lista) {
    var textos = new ArrayList<String>();
    if (lista.isArray()) {
      lista.forEach(e -> textos.add(e.asString()));
    }
    return textos;
  }
}
