package dev.tramia.procedimiento.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.util.UUID;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Immutable
public class Provincia {

  @Id private UUID id;

  @JdbcTypeCode(SqlTypes.CHAR)
  @Column(length = 2)
  private String codigo;

  protected Provincia() {}

  public String getCodigo() {
    return codigo;
  }
}
