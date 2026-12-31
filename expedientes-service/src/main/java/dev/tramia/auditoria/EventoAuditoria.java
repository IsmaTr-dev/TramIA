package dev.tramia.auditoria;

import dev.tramia.comun.Actor;
import dev.tramia.comun.Origen;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UuidGenerator;
import org.hibernate.type.SqlTypes;

@Entity
@Immutable
public class EventoAuditoria {

  @Id
  @GeneratedValue
  @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
  private UUID id;

  private UUID expedienteId;
  private String usuario;

  @Enumerated(EnumType.STRING)
  @JdbcTypeCode(SqlTypes.VARCHAR)
  private Origen origen;

  @Enumerated(EnumType.STRING)
  @JdbcTypeCode(SqlTypes.VARCHAR)
  private AccionAuditoria accion;

  @JdbcTypeCode(SqlTypes.JSON)
  private Map<String, Object> antes;

  @JdbcTypeCode(SqlTypes.JSON)
  private Map<String, Object> despues;

  private UUID aprobacionId;
  private Instant creadoEn;

  protected EventoAuditoria() {}

  EventoAuditoria(
      UUID expedienteId,
      Actor actor,
      AccionAuditoria accion,
      Map<String, Object> antes,
      Map<String, Object> despues,
      Instant ahora) {
    this.expedienteId = expedienteId;
    this.usuario = actor.usuario();
    this.origen = actor.origen();
    this.aprobacionId = actor.aprobacionId();
    this.accion = accion;
    this.antes = antes;
    this.despues = despues;
    this.creadoEn = ahora;
  }
}
