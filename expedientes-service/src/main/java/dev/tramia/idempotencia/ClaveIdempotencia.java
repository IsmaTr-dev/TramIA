package dev.tramia.idempotencia;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UuidGenerator;
import org.hibernate.type.SqlTypes;

@Entity
@Immutable
public class ClaveIdempotencia {

  @Id
  @GeneratedValue
  @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
  private UUID id;

  private String usuario;
  private String clave;
  private String operacion;

  @JdbcTypeCode(SqlTypes.CHAR)
  @Column(length = 64)
  private String huella;

  private UUID expedienteId;

  @JdbcTypeCode(SqlTypes.JSON)
  private String respuesta;

  private Instant creadoEn;

  protected ClaveIdempotencia() {}

  ClaveIdempotencia(
      String usuario,
      String clave,
      String operacion,
      String huella,
      UUID expedienteId,
      String respuesta,
      Instant ahora) {
    this.usuario = usuario;
    this.clave = clave;
    this.operacion = operacion;
    this.huella = huella;
    this.expedienteId = expedienteId;
    this.respuesta = respuesta;
    this.creadoEn = ahora;
  }

  String getHuella() {
    return huella;
  }

  String getRespuesta() {
    return respuesta;
  }
}
