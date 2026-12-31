package dev.tramia.procedimiento.model;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import java.util.Set;
import java.util.UUID;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Immutable
public class Fase {

  @Id private UUID id;
  private UUID procedimientoVersionId;
  private String codigo;
  private int orden;

  @JdbcTypeCode(SqlTypes.JSON)
  private String formularioSchema;

  @ElementCollection
  @CollectionTable(name = "fase_documento_permitido", joinColumns = @JoinColumn(name = "fase_id"))
  @Column(name = "tipo_documento_id")
  private Set<UUID> documentosPermitidos;

  protected Fase() {}

  public UUID getId() {
    return id;
  }

  public String getCodigo() {
    return codigo;
  }

  /** JSON Schema del formulario, o {@code null} si la fase no tiene. */
  public String getFormularioSchema() {
    return formularioSchema;
  }

  public Set<UUID> getDocumentosPermitidos() {
    return documentosPermitidos;
  }
}
