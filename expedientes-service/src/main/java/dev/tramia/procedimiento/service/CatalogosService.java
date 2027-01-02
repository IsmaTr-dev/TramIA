package dev.tramia.procedimiento.service;

import dev.tramia.comun.CodigoError;
import dev.tramia.comun.ErrorDominio;
import dev.tramia.procedimiento.dto.DefinicionFase;
import dev.tramia.procedimiento.dto.DefinicionProcedimiento;
import dev.tramia.procedimiento.dto.DefinicionTipoDocumento;
import dev.tramia.procedimiento.dto.DefinicionTransicion;
import dev.tramia.procedimiento.dto.ProvinciaCatalogo;
import dev.tramia.procedimiento.repository.ProcedimientoVersionRepository;
import java.sql.Array;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/** Las consultas de lo que la aplicación solo lee: procedimientos y provincias. */
@Service
@Transactional(readOnly = true)
public class CatalogosService {

  private final JdbcClient jdbc;
  private final JsonMapper json;
  private final ProcedimientoVersionRepository versiones;

  CatalogosService(JdbcClient jdbc, JsonMapper json, ProcedimientoVersionRepository versiones) {
    this.jdbc = jdbc;
    this.json = json;
    this.versiones = versiones;
  }

  /** La versión con la que se crean hoy los expedientes. */
  public DefinicionProcedimiento vigente(String codigo) {
    var version =
        versiones
            .vigente(codigo)
            .orElseThrow(() -> noEncontrado("No existe el procedimiento " + codigo));
    return version(version.getId());
  }

  public DefinicionProcedimiento version(UUID versionId) {
    return jdbc.sql(
            """
            select p.codigo, p.nombre, v.numero
            from procedimiento_version v join procedimiento p on p.id = v.procedimiento_id
            where v.id = ?
            """)
        .param(versionId)
        .query((fila, n) ->
            new DefinicionProcedimiento(
                fila.getString("codigo"),
                fila.getString("nombre"),
                versionId,
                fila.getInt("numero"),
                fases(versionId),
                transiciones(versionId),
                tiposDocumento(versionId)))
        .optional()
        .orElseThrow(() -> noEncontrado("No existe la versión de procedimiento " + versionId));
  }

  public List<ProvinciaCatalogo> provincias() {
    return jdbc.sql("select id, codigo, nombre from provincia order by nombre")
        .query((fila, n) ->
            new ProvinciaCatalogo(
                fila.getObject("id", UUID.class),
                fila.getString("codigo"),
                fila.getString("nombre")))
        .list();
  }

  private List<DefinicionFase> fases(UUID versionId) {
    return jdbc.sql(
            """
            select f.codigo, f.nombre, f.orden, f.formulario_schema::text as formulario,
                   array(select t.codigo from fase_documento_permitido p
                         join tipo_documento t on t.id = p.tipo_documento_id
                         where p.fase_id = f.id order by t.codigo) as documentos
            from fase f where f.procedimiento_version_id = ? order by f.orden
            """)
        .param(versionId)
        .query((fila, n) ->
            new DefinicionFase(
                fila.getString("codigo"),
                fila.getString("nombre"),
                fila.getInt("orden"),
                objeto(fila.getString("formulario")),
                textos(fila, "documentos")))
        .list();
  }

  private List<DefinicionTransicion> transiciones(UUID versionId) {
    return jdbc.sql(
            """
            select o.codigo as origen, d.codigo as destino, t.exige_formulario,
                   array(select td.codigo from transicion_documento_requerido r
                         join tipo_documento td on td.id = r.tipo_documento_id
                         where r.transicion_id = t.id order by td.codigo) as documentos
            from transicion t
            join fase o on o.id = t.fase_origen_id
            join fase d on d.id = t.fase_destino_id
            where o.procedimiento_version_id = ? order by o.orden, d.orden
            """)
        .param(versionId)
        .query((fila, n) ->
            new DefinicionTransicion(
                fila.getString("origen"),
                fila.getString("destino"),
                fila.getBoolean("exige_formulario"),
                textos(fila, "documentos")))
        .list();
  }

  /** Los tipos que se pueden subir en alguna fase de esa versión. */
  private List<DefinicionTipoDocumento> tiposDocumento(UUID versionId) {
    return jdbc.sql(
            """
            select distinct t.codigo, t.nombre
            from tipo_documento t
            join fase_documento_permitido p on p.tipo_documento_id = t.id
            join fase f on f.id = p.fase_id
            where f.procedimiento_version_id = ? order by t.codigo
            """)
        .param(versionId)
        .query((fila, n) ->
            new DefinicionTipoDocumento(fila.getString("codigo"), fila.getString("nombre")))
        .list();
  }

  private Map<String, Object> objeto(String texto) {
    return texto == null ? null : json.readValue(texto, new TypeReference<>() {});
  }

  private static List<String> textos(ResultSet fila, String columna) throws SQLException {
    Array valores = fila.getArray(columna);
    return List.of((String[]) valores.getArray());
  }

  private static ErrorDominio noEncontrado(String mensaje) {
    return new ErrorDominio(CodigoError.NO_ENCONTRADO, mensaje);
  }
}
