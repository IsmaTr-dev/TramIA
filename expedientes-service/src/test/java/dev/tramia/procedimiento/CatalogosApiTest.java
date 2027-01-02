package dev.tramia.procedimiento;

import static org.assertj.core.api.Assertions.assertThat;

import dev.tramia.ApiTest;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class CatalogosApiTest extends ApiTest {

  @Test
  void elProcedimientoTraeLaDefinicionVigente() {
    var definicion = consultar("/procedimientos/SUB").json();

    assertThat(definicion.path("codigo").asString()).isEqualTo("SUB");
    assertThat(definicion.path("versionId").asString()).isNotBlank();
    assertThat(textos(definicion.path("fases"), "codigo"))
        .containsExactly("SOLICITUD", "VALORACION", "RESOLUCION", "CIERRE");
    var solicitud = definicion.path("fases").get(0);
    assertThat(solicitud.path("formulario").path("properties").has("titulo")).isTrue();
    assertThat(solicitud.path("documentosPermitidos")).hasSize(2);
    assertThat(definicion.path("fases").get(3).path("formulario").isNull()).isTrue();
    var primera = definicion.path("transiciones").get(0);
    assertThat(primera.path("origen").asString()).isEqualTo("SOLICITUD");
    assertThat(primera.path("destino").asString()).isEqualTo("VALORACION");
    assertThat(primera.path("exigeFormulario").asBoolean()).isTrue();
    assertThat(primera.path("documentosRequeridos").get(0).asString())
        .isEqualTo("SOLICITUD_FIRMADA");
    assertThat(textos(definicion.path("tiposDocumento"), "codigo")).hasSize(4);
  }

  @Test
  void unaVersionSePuedePedirPorSuId() {
    var vigente = consultar("/procedimientos/SUB").json();

    var porId = consultar("/procedimiento-versiones/" + vigente.path("versionId").asString());

    assertThat(porId.estado()).isEqualTo(200);
    assertThat(porId.json()).isEqualTo(vigente);
  }

  @Test
  void loQueNoExisteEsUn404() {
    assertThat(consultar("/procedimientos/NADA").estado()).isEqualTo(404);
    assertThat(consultar("/procedimiento-versiones/" + UUID.randomUUID()).estado()).isEqualTo(404);
  }

  @Test
  void estanLasProvinciasPorNombre() {
    var provincias = consultar("/provincias").json();

    assertThat(provincias).hasSize(52);
    assertThat(textos(provincias, "codigo")).contains("41");
  }

  private static List<String> textos(JsonNode lista, String campo) {
    var textos = new ArrayList<String>();
    lista.forEach(elemento -> textos.add(elemento.path(campo).asString()));
    return textos;
  }
}
