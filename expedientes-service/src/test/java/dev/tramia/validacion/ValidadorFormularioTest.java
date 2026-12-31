package dev.tramia.validacion;

import static org.assertj.core.api.Assertions.assertThat;

import dev.tramia.IntegracionTest;
import dev.tramia.comun.Fallo;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/** Se prueba contra los esquemas que se cargan de verdad, no contra copias. */
class ValidadorFormularioTest extends IntegracionTest {

  private static final Map<String, Object> SOLICITUD =
      Map.of(
          "titulo", "Huerto urbano",
          "descripcion", "Huerto comunitario en el barrio",
          "presupuestoTotal", 12000,
          "importeSolicitado", 8000.50,
          "fechaInicioPrevista", "2027-03-01");

  @Autowired ValidadorFormulario validador;
  @Autowired JdbcTemplate jdbc;

  @Test
  void unaSolicitudCompletaNoTieneFallos() {
    var resultado = validar("SOLICITUD", SOLICITUD);

    assertThat(resultado.faltan()).isEmpty();
    assertThat(resultado.erroneos()).isEmpty();
  }

  @Test
  void loQueFaltaSeSeparaDeLoErroneo() {
    var resultado = validar("SOLICITUD", Map.of("titulo", "Huerto urbano"));

    assertThat(resultado.faltan())
        .extracting(Fallo::campo)
        .containsExactlyInAnyOrder(
            "descripcion", "presupuestoTotal", "importeSolicitado", "fechaInicioPrevista");
    assertThat(resultado.erroneos()).isEmpty();
  }

  @Test
  void compruebaTiposFechasYCamposDesconocidos() {
    var resultado =
        validar(
            "SOLICITUD",
            Map.of(
                "fechaInicioPrevista", "2027-02-30",
                "presupuestoTotal", "mucho",
                "importeSolicitado", 0,
                "inventado", "x"));

    assertThat(resultado.erroneos())
        .extracting(Fallo::campo)
        .containsExactlyInAnyOrder(
            "fechaInicioPrevista", "presupuestoTotal", "importeSolicitado", "inventado");
    assertThat(resultado.erroneos()).allSatisfy(f -> assertThat(f.motivo()).isNotBlank());
  }

  @Test
  void laPuntuacionVaDeCeroACien() {
    assertThat(validar("VALORACION", Map.of("puntuacion", 150)).erroneos())
        .extracting(Fallo::campo)
        .containsExactly("puntuacion");
  }

  @Test
  void elImporteSoloSeExigeSiSeConcede() {
    var concedida = validar("RESOLUCION", Map.of("sentido", "CONCEDIDA"));
    var denegada =
        validar(
            "RESOLUCION",
            Map.of("sentido", "DENEGADA", "fecha", "2027-01-10", "motivacion", "Sin crédito"));

    assertThat(concedida.faltan()).extracting(Fallo::campo).contains("importeConcedido");
    assertThat(denegada.faltan()).isEmpty();
    assertThat(denegada.erroneos()).isEmpty();
  }

  @Test
  void unaDenegadaNoAdmiteImporte() {
    var resultado = validar("RESOLUCION", Map.of("sentido", "DENEGADA", "importeConcedido", 100));

    assertThat(resultado.erroneos()).extracting(Fallo::campo).containsExactly("importeConcedido");
  }

  @Test
  void unBorradorConImporteYSinSentidoNoEsErroneo() {
    assertThat(validar("RESOLUCION", Map.of("importeConcedido", 100)).erroneos()).isEmpty();
  }

  private ResultadoValidacion validar(String fase, Map<String, Object> datos) {
    var schema =
        jdbc.queryForObject(
            """
            select f.formulario_schema::text
            from fase f
            join procedimiento_version v on v.id = f.procedimiento_version_id and v.numero = 1
            join procedimiento p on p.id = v.procedimiento_id and p.codigo = 'SUB'
            where f.codigo = ?
            """,
            String.class,
            fase);
    return validador.validar(schema, datos);
  }
}
