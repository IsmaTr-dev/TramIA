package dev.tramia.seguridad;

import static org.assertj.core.api.Assertions.assertThat;

import dev.tramia.ApiTest;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;

class AccesoTest extends ApiTest {

  @Test
  void sinClaveSeResponde401() {
    var respuesta = pedir(HttpMethod.GET, "/expedientes", null, null, Map.of());

    assertThat(respuesta.estado()).isEqualTo(401);
    assertThat(respuesta.codigo()).isEqualTo("NO_AUTENTICADO");
    assertThat(respuesta.cabeceras().getContentType().toString())
        .startsWith("application/problem+json");
    assertThat(respuesta.cabeceras().getFirst(HttpHeaders.WWW_AUTHENTICATE)).isEqualTo("Bearer");
  }

  @Test
  void conUnaClaveDesconocidaSeResponde401() {
    var respuesta = pedir(HttpMethod.GET, "/expedientes", "otra", null, Map.of());

    assertThat(respuesta.estado()).isEqualTo(401);
  }

  @Test
  void laClaveDeSoloLecturaNoPuedeEscribir() {
    var respuesta =
        pedir(HttpMethod.POST, "/expedientes", CLAVE_MCP, "{}", Map.of("Idempotency-Key", "x"));

    assertThat(respuesta.estado()).isEqualTo(403);
    assertThat(respuesta.codigo()).isEqualTo("SIN_PERMISO");
  }

  @Test
  void laClaveDeSoloLecturaSiPuedeLeer() {
    var respuesta = pedir(HttpMethod.GET, "/no-existe", CLAVE_MCP, null, Map.of());

    assertThat(respuesta.estado()).isEqualTo(404);
    assertThat(respuesta.codigo()).isEqualTo("NO_ENCONTRADO");
  }

  @Test
  void elRestoDeActuatorTambienPideClave() {
    assertThat(pedir(HttpMethod.GET, "/actuator/env", null, null, Map.of()).estado())
        .isEqualTo(401);
  }
}
