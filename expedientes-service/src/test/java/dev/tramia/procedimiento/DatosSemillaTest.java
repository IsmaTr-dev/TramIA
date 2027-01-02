package dev.tramia.procedimiento;

import static java.util.stream.Collectors.toMap;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.tramia.IntegracionTest;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class DatosSemillaTest extends IntegracionTest {

  private static final String VERSION_1 =
      """
      from fase f
      join procedimiento_version v on v.id = f.procedimiento_version_id and v.numero = 1
      join procedimiento p on p.id = v.procedimiento_id and p.codigo = 'SUB'
      """;

  @Autowired JdbcTemplate jdbc;
  @Autowired JsonMapper json;

  @Test
  void elProcedimientoTieneCuatroFasesYSoloCierreSinFormulario() {
    var fases =
        jdbc.queryForList(
            "select f.codigo || ':' || (f.formulario_schema is not null) "
                + VERSION_1
                + " order by f.orden",
            String.class);

    assertThat(fases)
        .containsExactly("SOLICITUD:true", "VALORACION:true", "RESOLUCION:true", "CIERRE:false");
  }

  @Test
  void cadaFormularioDiceElOrdenDeTodosSusCampos() {
    var ordenes =
        Map.of(
            "SOLICITUD",
            List.of(
                "titulo",
                "descripcion",
                "presupuestoTotal",
                "importeSolicitado",
                "fechaInicioPrevista"),
            "VALORACION",
            List.of("puntuacion", "informe", "propuesta"),
            "RESOLUCION",
            List.of("sentido", "importeConcedido", "fecha", "motivacion"));

    ordenes.forEach((fase, esperado) -> {
      var formulario = formulario(fase);
      var orden = formulario.path("x-orden").valueStream().map(JsonNode::asString).toList();

      assertThat(orden).as(fase).containsExactlyElementsOf(esperado);
      assertThat(formulario.path("properties").propertyNames())
          .as(fase)
          .containsExactlyInAnyOrderElementsOf(orden);
    });
  }

  @Test
  void losTextosLargosYLosImportesDicenSuControl() {
    assertThat(controles("SOLICITUD"))
        .containsExactlyInAnyOrder(
            "descripcion:textarea", "presupuestoTotal:importe", "importeSolicitado:importe");
    assertThat(controles("VALORACION")).containsExactly("informe:textarea");
    assertThat(controles("RESOLUCION"))
        .containsExactlyInAnyOrder("importeConcedido:importe", "motivacion:textarea");
  }

  @Test
  void cadaValorDeUnaListaTieneSuEtiqueta() {
    assertThat(etiquetas("VALORACION", "propuesta"))
        .isEqualTo(Map.of("FAVORABLE", "Favorable", "DESFAVORABLE", "Desfavorable"));
    assertThat(etiquetas("RESOLUCION", "sentido"))
        .isEqualTo(Map.of("CONCEDIDA", "Concedida", "DENEGADA", "Denegada"));
  }

  private JsonNode formulario(String fase) {
    return json.readTree(
        jdbc.queryForObject(
            "select f.formulario_schema::text " + VERSION_1 + " where f.codigo = ?",
            String.class,
            fase));
  }

  private List<String> controles(String fase) {
    return formulario(fase).path("properties").properties().stream()
        .filter(campo -> campo.getValue().has("x-control"))
        .map(campo -> campo.getKey() + ":" + campo.getValue().path("x-control").asString())
        .toList();
  }

  private Map<String, String> etiquetas(String fase, String campo) {
    var etiquetas = formulario(fase).path("properties").path(campo).path("x-etiquetas");
    return etiquetas.properties().stream()
        .collect(toMap(Map.Entry::getKey, e -> e.getValue().asString()));
  }

  @Test
  void cadaTransicionExigeElFormularioYSuDocumento() {
    var transiciones =
        jdbc.queryForList(
            "select f.codigo || '>' || d.codigo || ':' || t.exige_formulario || ':' || td.codigo "
                + VERSION_1
                + """
                join transicion t on t.fase_origen_id = f.id
                join fase d on d.id = t.fase_destino_id
                join transicion_documento_requerido r on r.transicion_id = t.id
                join tipo_documento td on td.id = r.tipo_documento_id
                order by f.orden
                """,
            String.class);

    assertThat(transiciones)
        .containsExactly(
            "SOLICITUD>VALORACION:true:SOLICITUD_FIRMADA",
            "VALORACION>RESOLUCION:true:INFORME_VALORACION",
            "RESOLUCION>CIERRE:true:RESOLUCION");
  }

  @Test
  void enSolicitudSePuedeSubirTambienLaMemoria() {
    var permitidos =
        jdbc.queryForList(
            "select td.codigo "
                + VERSION_1
                + """
                join fase_documento_permitido dp on dp.fase_id = f.id
                join tipo_documento td on td.id = dp.tipo_documento_id
                where f.codigo = 'SOLICITUD'
                """,
            String.class);

    assertThat(permitidos).containsExactlyInAnyOrder("SOLICITUD_FIRMADA", "MEMORIA_PROYECTO");
  }

  @Test
  void estanLas52ProvinciasConElCodigoDelIne() {
    var codigos = jdbc.queryForList("select codigo from provincia order by codigo", String.class);

    assertThat(codigos).hasSize(52).startsWith("01", "02").endsWith("51", "52");
    assertThat(
            jdbc.queryForObject("select nombre from provincia where codigo = '41'", String.class))
        .isEqualTo("Sevilla");
  }

  @Test
  void laAplicacionSoloPuedeLeerLasDefiniciones() {
    for (var tabla :
        List.of(
            "procedimiento",
            "procedimiento_version",
            "fase",
            "transicion",
            "tipo_documento",
            "fase_documento_permitido",
            "transicion_documento_requerido",
            "provincia")) {
      assertThatThrownBy(() -> jdbc.execute("delete from " + tabla))
          .as(tabla)
          .hasStackTraceContaining("permission denied");
    }
  }

  @Test
  void noSePuedeExigirUnDocumentoQueLaFaseDeOrigenNoPermite() {
    var sql =
        """
        insert into transicion_documento_requerido (transicion_id, fase_id, tipo_documento_id)
        select t.id, t.fase_origen_id, td.id
        from transicion t
        join fase o on o.id = t.fase_origen_id and o.codigo = 'VALORACION'
        cross join tipo_documento td
        where td.codigo = 'RESOLUCION'
        """;

    assertThatThrownBy(() -> comoDueno().execute(sql))
        .hasStackTraceContaining("violates foreign key constraint");
  }
}
