package dev.tramia.expediente;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.tramia.Ejemplos;
import dev.tramia.comun.CodigoError;
import dev.tramia.comun.Fallo;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Cada test publica su propio procedimiento de dos fases, para no alterar el de subvención que
 * comparten los demás.
 */
class VersionProcedimientoTest extends DominioTest {

  private static final String CON_TITULO =
      """
      {"type": "object", "properties": {"titulo": {"type": "string"}}, "required": ["titulo"]}
      """;

  private final JdbcTemplate dueno = comoDueno();

  @Test
  void unaTransicionQueNoExigeNadaAvanzaSinFormularioNiDocumentos() {
    var codigo = nuevoProcedimiento();
    publicar(codigo, 1, false, null);

    var alta = expedientes.crear(sinNada(codigo), ANA, clave());

    assertThat(alta.numero()).startsWith(codigo + "-");
    assertThat(expedientes.avanzar(alta.expedienteId(), "FIN", 0, ANA, clave()).fase())
        .isEqualTo("FIN");
  }

  @Test
  void unaTransicionPuedeExigirSoloElFormulario() {
    var codigo = nuevoProcedimiento();
    publicar(codigo, 1, true, null);

    var error =
        error(
            CodigoError.REQUISITOS_PENDIENTES,
            () -> expedientes.crear(sinNada(codigo), ANA, clave()));

    assertThat(error.campos()).extracting(Fallo::campo).containsExactly("titulo");
    assertThat(error.documentos()).isEmpty();
  }

  @Test
  void unaTransicionPuedeExigirSoloUnDocumento() {
    var codigo = nuevoProcedimiento();
    publicar(codigo, 1, false, "SOLICITUD_FIRMADA");

    var error =
        error(
            CodigoError.REQUISITOS_PENDIENTES,
            () -> expedientes.crear(sinNada(codigo), ANA, clave()));

    assertThat(error.campos()).isEmpty();
    assertThat(error.documentos()).containsExactly("SOLICITUD_FIRMADA");
  }

  @Test
  void unaVersionNuevaNoAlteraLosExpedientesExistentes() {
    var codigo = nuevoProcedimiento();
    publicar(codigo, 1, false, null);
    var antiguo = expedientes.crear(sinNada(codigo), ANA, clave()).expedienteId();

    publicar(codigo, 2, true, "SOLICITUD_FIRMADA");

    assertThat(versionDe(antiguo)).isEqualTo(1);
    assertThat(expedientes.requisitosPendientes(antiguo).getFirst().campos()).isEmpty();
    assertThat(expedientes.avanzar(antiguo, "FIN", 0, ANA, clave()).fase()).isEqualTo("FIN");

    var completo =
        new AltaExpediente(
            codigo,
            Ejemplos.interesado(sevilla()),
            Map.of("titulo", "Huerto"),
            List.of(Ejemplos.documento("SOLICITUD_FIRMADA")));
    var nuevo = expedientes.crear(completo, ANA, clave()).expedienteId();
    assertThat(versionDe(nuevo)).isEqualTo(2);
    error(
        CodigoError.REQUISITOS_PENDIENTES, () -> expedientes.crear(sinNada(codigo), ANA, clave()));
  }

  @Test
  void unExpedienteNoPuedeApuntarAUnaFaseDeOtraVersion() {
    var codigo = nuevoProcedimiento();
    publicar(codigo, 1, false, null);
    var antiguo = expedientes.crear(sinNada(codigo), ANA, clave()).expedienteId();
    publicar(codigo, 2, false, null);

    assertThatThrownBy(() ->
            dueno.update(
                """
                update expediente set fase_actual_id = (
                  select f.id from fase f
                  join procedimiento_version v on v.id = f.procedimiento_version_id and v.numero = 2
                  join procedimiento p on p.id = v.procedimiento_id and p.codigo = ?
                  where f.codigo = 'FIN')
                where id = ?
                """,
                codigo,
                antiguo))
        .hasStackTraceContaining("violates foreign key constraint");
  }

  private String nuevoProcedimiento() {
    var codigo = "P" + UUID.randomUUID().toString().substring(0, 7).toUpperCase();
    dueno.update("insert into procedimiento (codigo, nombre) values (?, 'De prueba')", codigo);
    return codigo;
  }

  /** Dos fases, INICIO y FIN, y una transición que exige lo que se indique. */
  private void publicar(String codigo, int numero, boolean exigeFormulario, String documento) {
    var version =
        dueno.queryForObject(
            """
            insert into procedimiento_version (procedimiento_id, numero)
            select id, ? from procedimiento where codigo = ? returning id
            """,
            UUID.class,
            numero,
            codigo);
    var inicio = fase(version, "INICIO", 1, CON_TITULO);
    var fin = fase(version, "FIN", 2, null);
    var transicion =
        dueno.queryForObject(
            "insert into transicion (fase_origen_id, fase_destino_id, exige_formulario) values (?, ?, ?) returning id",
            UUID.class,
            inicio,
            fin,
            exigeFormulario);
    if (documento != null) {
      var tipo =
          dueno.queryForObject(
              "select id from tipo_documento where codigo = ?", UUID.class, documento);
      dueno.update(
          "insert into fase_documento_permitido (fase_id, tipo_documento_id) values (?, ?)",
          inicio,
          tipo);
      dueno.update(
          "insert into transicion_documento_requerido (transicion_id, fase_id, tipo_documento_id) values (?, ?, ?)",
          transicion,
          inicio,
          tipo);
    }
  }

  private UUID fase(UUID version, String codigo, int orden, String schema) {
    return dueno.queryForObject(
        """
        insert into fase (procedimiento_version_id, codigo, nombre, orden, formulario_schema)
        values (?, ?, ?, ?, ?::jsonb) returning id
        """,
        UUID.class,
        version,
        codigo,
        codigo,
        orden,
        schema);
  }

  private AltaExpediente sinNada(String codigo) {
    return new AltaExpediente(codigo, Ejemplos.interesado(sevilla()), Map.of(), List.of());
  }

  private int versionDe(UUID expedienteId) {
    return jdbc.queryForObject(
        """
        select v.numero from expediente e
        join procedimiento_version v on v.id = e.procedimiento_version_id
        where e.id = ?
        """,
        Integer.class,
        expedienteId);
  }
}
