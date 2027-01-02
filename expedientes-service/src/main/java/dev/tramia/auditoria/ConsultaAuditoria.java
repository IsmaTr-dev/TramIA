package dev.tramia.auditoria;

import dev.tramia.comun.Origen;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

@Component
public class ConsultaAuditoria {

  private final JdbcClient jdbc;
  private final JsonMapper json;

  ConsultaAuditoria(JdbcClient jdbc, JsonMapper json) {
    this.jdbc = jdbc;
    this.json = json;
  }

  /** Por orden cronológico. */
  public List<EventoConsulta> de(UUID expedienteId) {
    return jdbc.sql(
            """
            select id, usuario, origen, accion, antes::text as antes, despues::text as despues,
                   aprobacion_id, creado_en
            from evento_auditoria where expediente_id = ? order by creado_en, id
            """)
        .param(expedienteId)
        .query((fila, n) ->
            new EventoConsulta(
                fila.getObject("id", UUID.class),
                fila.getString("usuario"),
                Origen.valueOf(fila.getString("origen")),
                AccionAuditoria.valueOf(fila.getString("accion")),
                objeto(fila.getString("antes")),
                objeto(fila.getString("despues")),
                fila.getObject("aprobacion_id", UUID.class),
                fila.getObject("creado_en", OffsetDateTime.class).toInstant()))
        .list();
  }

  private Map<String, Object> objeto(String texto) {
    return texto == null ? null : json.readValue(texto, new TypeReference<>() {});
  }
}
