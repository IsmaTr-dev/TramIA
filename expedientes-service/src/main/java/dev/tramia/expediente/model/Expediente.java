package dev.tramia.expediente.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;

@Entity
public class Expediente {

  @Id
  @GeneratedValue
  @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
  private UUID id;

  private String numero;
  private UUID procedimientoVersionId;
  private UUID faseActualId;

  // Solo la cambia ExpedienteRepository.tomarVersion, que detecta las ediciones simultáneas
  @Column(updatable = false)
  private int version;

  private String creadoPor;
  private Instant creadoEn;
  private String actualizadoPor;
  private Instant actualizadoEn;

  protected Expediente() {}

  public Expediente(
      String numero,
      UUID procedimientoVersionId,
      UUID faseActualId,
      String usuario,
      Instant ahora) {
    this.numero = numero;
    this.procedimientoVersionId = procedimientoVersionId;
    this.faseActualId = faseActualId;
    this.creadoPor = usuario;
    this.creadoEn = ahora;
    this.actualizadoPor = usuario;
    this.actualizadoEn = ahora;
  }

  public UUID getId() {
    return id;
  }

  public String getNumero() {
    return numero;
  }

  public UUID getProcedimientoVersionId() {
    return procedimientoVersionId;
  }

  public UUID getFaseActualId() {
    return faseActualId;
  }

  public int getVersion() {
    return version;
  }

  public void cambiarDeFase(UUID faseId) {
    this.faseActualId = faseId;
  }
}
