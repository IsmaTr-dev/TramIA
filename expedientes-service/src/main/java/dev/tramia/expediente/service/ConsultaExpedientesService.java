package dev.tramia.expediente.service;

import dev.tramia.comun.CodigoError;
import dev.tramia.comun.ErrorDominio;
import dev.tramia.expediente.dto.DatosInteresado;
import dev.tramia.expediente.dto.DetalleExpediente;
import dev.tramia.expediente.dto.DocumentoAportado;
import dev.tramia.expediente.dto.FaseRecorrida;
import dev.tramia.expediente.dto.FicheroDocumento;
import dev.tramia.expediente.dto.FiltroExpedientes;
import dev.tramia.expediente.dto.PaginaExpedientes;
import dev.tramia.expediente.dto.ResumenExpediente;
import dev.tramia.expediente.model.Sexo;
import dev.tramia.validacion.Nif;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.Normalizer;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/** Las lecturas de expedientes: buscador, detalle y documentos. */
@Service
// Todo lo de una respuesta se lee de la misma foto de la base de datos
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class ConsultaExpedientesService {

  // La ñ cuenta como n: quien busca no siempre puede escribirla
  private static final String CON_TILDE = "áàäâéèëêíìïîóòöôúùüûñ";
  private static final String SIN_TILDE = "aaaaeeeeiiiioooouuuun";
  private static final Pattern SEPARADORES =
      Pattern.compile("[\\s,]+", Pattern.UNICODE_CHARACTER_CLASS);

  private final JdbcClient jdbc;
  private final JsonMapper json;

  ConsultaExpedientesService(JdbcClient jdbc, JsonMapper json) {
    this.jdbc = jdbc;
    this.json = json;
  }

  /** Los más recientes primero. */
  public PaginaExpedientes buscar(FiltroExpedientes filtro, int page, int size) {
    var condiciones = new ArrayList<String>();
    var valores = new LinkedHashMap<String, Object>();
    if (hay(filtro.numero())) {
      // Vale un trozo, como el año: con strpos no hay comodines
      condiciones.add("strpos(e.numero, :numero) > 0");
      valores.put("numero", filtro.numero().strip().toUpperCase());
    }
    if (hay(filtro.nif())) {
      condiciones.add("i.nif = :nif");
      valores.put("nif", Nif.normalizar(filtro.nif()));
    }
    var palabras = palabras(filtro.nombre());
    for (var i = 0; i < palabras.size(); i++) {
      // strpos en lugar de like: lo que se busca no tiene comodines
      condiciones.add(
          "strpos("
              + sinTildes("i.nombre || ' ' || i.apellidos")
              + ", "
              + sinTildes(":nombre" + i)
              + ") > 0");
      valores.put("nombre" + i, palabras.get(i));
    }
    if (hay(filtro.fase())) {
      condiciones.add("f.codigo = :fase");
      valores.put("fase", filtro.fase().strip());
    }
    var desde =
        """
        from expediente e
        join interesado i on i.expediente_id = e.id
        join fase f on f.id = e.fase_actual_id
        """
            + (condiciones.isEmpty() ? "" : "where " + String.join(" and ", condiciones));

    var total = jdbc.sql("select count(*) " + desde).params(valores).query(Long.class).single();
    var contenido =
        jdbc.sql(
                "select e.id, e.numero, i.nif, i.nombre, i.apellidos, f.codigo as fase, e.creado_en "
                    + desde
                    + " order by e.creado_en desc, e.id desc limit :size offset :desplazamiento")
            .params(valores)
            .param("size", size)
            .param("desplazamiento", (long) page * size)
            .query((fila, n) ->
                new ResumenExpediente(
                    fila.getObject("id", UUID.class),
                    fila.getString("numero"),
                    fila.getString("nif"),
                    fila.getString("nombre"),
                    fila.getString("apellidos"),
                    fila.getString("fase"),
                    instante(fila, "creado_en")))
            .list();
    return new PaginaExpedientes(contenido, page, size, total);
  }

  public DetalleExpediente detalle(UUID expedienteId) {
    return jdbc.sql(
            """
            select e.numero, e.procedimiento_version_id, f.codigo as fase, e.version, e.creado_por,
                   e.creado_en, e.actualizado_por, e.actualizado_en
            from expediente e join fase f on f.id = e.fase_actual_id
            where e.id = ?
            """)
        .param(expedienteId)
        .query((fila, n) ->
            new DetalleExpediente(
                expedienteId,
                fila.getString("numero"),
                fila.getObject("procedimiento_version_id", UUID.class),
                fila.getString("fase"),
                fila.getInt("version"),
                fila.getString("creado_por"),
                instante(fila, "creado_en"),
                fila.getString("actualizado_por"),
                instante(fila, "actualizado_en"),
                interesado(expedienteId),
                fases(expedienteId),
                documentos(expedienteId)))
        .optional()
        .orElseThrow(() -> noEncontrado("No existe el expediente " + expedienteId));
  }

  /** Falla si el expediente no existe. */
  public void comprobarQueExiste(UUID expedienteId) {
    var existe =
        jdbc.sql("select exists(select 1 from expediente where id = ?)")
            .param(expedienteId)
            .query(Boolean.class)
            .single();
    if (!existe) {
      throw noEncontrado("No existe el expediente " + expedienteId);
    }
  }

  public FicheroDocumento fichero(UUID expedienteId, UUID documentoId) {
    return jdbc.sql(
            """
            select d.nombre_original, d.tipo_mime, d.tamano_bytes, d.ruta_almacenamiento
            from documento d join expediente_fase f on f.id = d.expediente_fase_id
            where d.id = ? and f.expediente_id = ?
            """)
        .params(documentoId, expedienteId)
        .query((fila, n) ->
            new FicheroDocumento(
                fila.getString("nombre_original"),
                fila.getString("tipo_mime"),
                fila.getLong("tamano_bytes"),
                fila.getString("ruta_almacenamiento")))
        .optional()
        .orElseThrow(() -> noEncontrado("El expediente no tiene el documento " + documentoId));
  }

  private DatosInteresado interesado(UUID expedienteId) {
    return jdbc.sql("select * from interesado where expediente_id = ?")
        .param(expedienteId)
        .query((fila, n) ->
            new DatosInteresado(
                fila.getString("nif"),
                fila.getString("nombre"),
                fila.getString("apellidos"),
                Sexo.valueOf(fila.getString("sexo")),
                fila.getObject("provincia_id", UUID.class),
                fila.getString("municipio"),
                fila.getString("codigo_postal"),
                fila.getString("calle"),
                fila.getString("numero"),
                fila.getString("piso"),
                fila.getString("letra"),
                fila.getString("email"),
                fila.getString("telefono")))
        .single();
  }

  private List<FaseRecorrida> fases(UUID expedienteId) {
    return jdbc.sql(
            """
            select f.codigo, ef.datos::text as datos, ef.entrada_en, ef.cerrada_en, ef.cerrada_por
            from expediente_fase ef join fase f on f.id = ef.fase_id
            where ef.expediente_id = ? order by f.orden
            """)
        .param(expedienteId)
        .query((fila, n) ->
            new FaseRecorrida(
                fila.getString("codigo"),
                objeto(fila.getString("datos")),
                instante(fila, "entrada_en"),
                instante(fila, "cerrada_en"),
                fila.getString("cerrada_por")))
        .list();
  }

  private List<DocumentoAportado> documentos(UUID expedienteId) {
    return jdbc.sql(
            """
            select d.id, f.codigo as fase, t.codigo as tipo, d.nombre_original, d.tipo_mime,
                   d.tamano_bytes, d.sha256, d.subido_por, d.subido_en
            from documento d
            join expediente_fase ef on ef.id = d.expediente_fase_id
            join fase f on f.id = ef.fase_id
            join tipo_documento t on t.id = d.tipo_documento_id
            where ef.expediente_id = ? order by d.subido_en, d.id
            """)
        .param(expedienteId)
        .query((fila, n) ->
            new DocumentoAportado(
                fila.getObject("id", UUID.class),
                fila.getString("fase"),
                fila.getString("tipo"),
                fila.getString("nombre_original"),
                fila.getString("tipo_mime"),
                fila.getLong("tamano_bytes"),
                fila.getString("sha256"),
                fila.getString("subido_por"),
                instante(fila, "subido_en")))
        .list();
  }

  private Map<String, Object> objeto(String texto) {
    return json.readValue(texto, new TypeReference<>() {});
  }

  /** Cada palabra se busca por separado, para que valga cualquier orden. */
  private static List<String> palabras(String nombre) {
    if (!hay(nombre)) {
      return List.of();
    }
    // NFC: una tilde pegada desde otro programa puede venir separada de su letra
    return SEPARADORES
        .splitAsStream(Normalizer.normalize(nombre, Normalizer.Form.NFC))
        .filter(palabra -> !palabra.isEmpty())
        .distinct()
        .toList();
  }

  private static String sinTildes(String expresion) {
    return "translate(lower(" + expresion + "), '" + CON_TILDE + "', '" + SIN_TILDE + "')";
  }

  private static boolean hay(String filtro) {
    return filtro != null && !filtro.isBlank();
  }

  private static Instant instante(ResultSet fila, String columna) throws SQLException {
    var valor = fila.getObject(columna, OffsetDateTime.class);
    return valor == null ? null : valor.toInstant();
  }

  private static ErrorDominio noEncontrado(String mensaje) {
    return new ErrorDominio(CodigoError.NO_ENCONTRADO, mensaje);
  }
}
