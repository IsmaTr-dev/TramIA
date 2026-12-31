package dev.tramia.procedimiento.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.util.UUID;
import org.hibernate.annotations.Immutable;

@Entity
@Immutable
public class ProcedimientoVersion {

  @Id private UUID id;
  private UUID procedimientoId;
  private int numero;

  protected ProcedimientoVersion() {}

  public UUID getId() {
    return id;
  }

  public UUID getProcedimientoId() {
    return procedimientoId;
  }
}
