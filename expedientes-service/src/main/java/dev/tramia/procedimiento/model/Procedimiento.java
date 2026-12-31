package dev.tramia.procedimiento.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.util.UUID;
import org.hibernate.annotations.Immutable;

@Entity
@Immutable
public class Procedimiento {

  @Id private UUID id;
  private String codigo;

  protected Procedimiento() {}

  public UUID getId() {
    return id;
  }

  public String getCodigo() {
    return codigo;
  }
}
