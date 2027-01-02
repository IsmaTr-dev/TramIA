package dev.tramia.expediente.controller;

import static dev.tramia.Peticiones.alta;
import static dev.tramia.Peticiones.clave;
import static dev.tramia.Peticiones.multipartAlta;
import static dev.tramia.Peticiones.multipartDocumento;
import static dev.tramia.Peticiones.pdf;
import static org.assertj.core.api.Assertions.assertThat;

import dev.tramia.ApiTest;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpMethod;
import tools.jackson.databind.JsonNode;

/** Un expediente del alta al cierre solo por HTTP. */
class TramitacionApiTest extends ApiTest {

  @ParameterizedTest
  @ValueSource(strings = {"CONCEDIDA", "DENEGADA"})
  void delAltaAlCierre(String sentido) {
    var provincia = provincia("41");
    var creado =
        escribir(
            HttpMethod.POST,
            "/expedientes",
            multipartAlta(
                alta(provincia, "SOLICITUD_FIRMADA"), pdf("solicitud " + UUID.randomUUID())));
    assertThat(creado.estado()).isEqualTo(201);
    var ruta = creado.cabeceras().getLocation().toString();

    avanzar(ruta, "VALORACION");

    // Sin el formulario ni el informe no se puede seguir, y se dice qué falta
    var pendientes = consultar(ruta + "/requisitos-pendientes").json().get(0);
    assertThat(pendientes.path("faseDestino").asString()).isEqualTo("RESOLUCION");
    assertThat(pendientes.path("documentos").get(0).asString()).isEqualTo("INFORME_VALORACION");
    var negado = intentarAvanzar(ruta, "RESOLUCION");
    assertThat(negado.estado()).isEqualTo(422);
    assertThat(negado.codigo()).isEqualTo("REQUISITOS_PENDIENTES");

    guardar(
        ruta,
        "VALORACION",
        Map.of("puntuacion", 80, "informe", "Viable", "propuesta", "FAVORABLE"));
    subir(ruta, "INFORME_VALORACION");
    avanzar(ruta, "RESOLUCION");

    var resolucion =
        new java.util.LinkedHashMap<String, Object>(
            Map.of("sentido", sentido, "fecha", "2027-02-01", "motivacion", "Según el informe"));
    if (sentido.equals("CONCEDIDA")) {
      resolucion.put("importeConcedido", 5000);
    }
    guardar(ruta, "RESOLUCION", resolucion);
    subir(ruta, "RESOLUCION");
    avanzar(ruta, "CIERRE");

    var detalle = consultar(ruta).json();
    assertThat(detalle.path("faseActual").asString()).isEqualTo("CIERRE");
    assertThat(detalle.path("fases")).hasSize(4);
    assertThat(detalle.path("documentos")).hasSize(3);
    assertThat(consultar(ruta + "/auditoria").json()).hasSize(8);
    assertThat(consultar(ruta + "/requisitos-pendientes").json()).isEmpty();
  }

  private void avanzar(String ruta, String fase) {
    var respuesta = intentarAvanzar(ruta, fase);
    assertThat(respuesta.estado()).as(new String(respuesta.cuerpo())).isEqualTo(200);
  }

  private Respuesta intentarAvanzar(String ruta, String fase) {
    return escribir(
        HttpMethod.POST,
        ruta + "/transiciones",
        Map.of("version", version(ruta), "faseDestino", fase));
  }

  private void guardar(String ruta, String fase, Map<String, Object> datos) {
    var respuesta =
        escribir(
            HttpMethod.PUT,
            ruta + "/fases/" + fase + "/formulario",
            Map.of("version", version(ruta), "datos", datos));
    assertThat(respuesta.estado()).as(new String(respuesta.cuerpo())).isEqualTo(200);
  }

  private void subir(String ruta, String tipo) {
    var respuesta =
        escribir(
            HttpMethod.POST,
            ruta + "/documentos",
            multipartDocumento(
                version(ruta), tipo, tipo + ".pdf", pdf(tipo + " " + UUID.randomUUID())));
    assertThat(respuesta.estado()).as(new String(respuesta.cuerpo())).isEqualTo(201);
  }

  private int version(String ruta) {
    return consultar(ruta).json().path("version").asInt();
  }

  private Respuesta escribir(HttpMethod metodo, String ruta, Object cuerpo) {
    return pedir(metodo, ruta, CLAVE_FRONTEND, cuerpo, Map.of("Idempotency-Key", clave()));
  }

  private UUID provincia(String codigo) {
    for (JsonNode provincia : consultar("/provincias").json()) {
      if (provincia.path("codigo").asString().equals(codigo)) {
        return UUID.fromString(provincia.path("id").asString());
      }
    }
    throw new AssertionError("No está la provincia " + codigo);
  }
}
