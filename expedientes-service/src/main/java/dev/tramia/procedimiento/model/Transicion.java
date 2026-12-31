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

@Entity
@Immutable
public class Transicion {

  @Id private UUID id;
  private UUID faseOrigenId;
  private UUID faseDestinoId;
  private boolean exigeFormulario;

  @ElementCollection
  @CollectionTable(
      name = "transicion_documento_requerido",
      joinColumns = @JoinColumn(name = "transicion_id"))
  @Column(name = "tipo_documento_id")
  private Set<UUID> documentosRequeridos;

  protected Transicion() {}

  public UUID getFaseDestinoId() {
    return faseDestinoId;
  }

  public boolean isExigeFormulario() {
    return exigeFormulario;
  }

  public Set<UUID> getDocumentosRequeridos() {
    return documentosRequeridos;
  }
}
