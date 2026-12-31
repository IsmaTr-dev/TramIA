package dev.tramia.expediente.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UuidGenerator;
import org.hibernate.type.SqlTypes;

@Entity
public class ExpedienteFase {

  @Id
  @GeneratedValue
  @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
  private UUID id;

  private UUID expedienteId;
  private UUID faseId;

  @JdbcTypeCode(SqlTypes.JSON)
  private Map<String, Object> datos;

  private Instant entradaEn;
  private Instant cerradaEn;
  private String cerradaPor;

  protected ExpedienteFase() {}

  public ExpedienteFase(UUID expedienteId, UUID faseId, Map<String, Object> datos, Instant ahora) {
    this.expedienteId = expedienteId;
    this.faseId = faseId;
    this.datos = new LinkedHashMap<>(datos);
    this.entradaEn = ahora;
  }

  public UUID getId() {
    return id;
  }

  public Map<String, Object> getDatos() {
    return datos;
  }

  public void guardar(Map<String, Object> nuevos) {
    this.datos = new LinkedHashMap<>(nuevos);
  }

  public void cerrar(String usuario, Instant ahora) {
    this.cerradaPor = usuario;
    this.cerradaEn = ahora;
  }
}
