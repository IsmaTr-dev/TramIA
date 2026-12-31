package dev.tramia.expediente.model;

import dev.tramia.expediente.dto.NuevoDocumento;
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

/** La ficha de un documento; el fichero se guarda aparte. */
@Entity
@Immutable
public class Documento {

  @Id
  @GeneratedValue
  @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
  private UUID id;

  private UUID expedienteFaseId;
  private UUID tipoDocumentoId;
  private String nombreOriginal;
  private String tipoMime;
  private long tamanoBytes;

  @JdbcTypeCode(SqlTypes.CHAR)
  @Column(length = 64)
  private String sha256;

  private String rutaAlmacenamiento;
  private String subidoPor;
  private Instant subidoEn;

  protected Documento() {}

  public Documento(
      UUID expedienteFaseId,
      UUID tipoDocumentoId,
      NuevoDocumento nuevo,
      String usuario,
      Instant ahora) {
    this.expedienteFaseId = expedienteFaseId;
    this.tipoDocumentoId = tipoDocumentoId;
    this.nombreOriginal = nuevo.nombreOriginal();
    this.tipoMime = nuevo.tipoMime();
    this.tamanoBytes = nuevo.tamanoBytes();
    this.sha256 = nuevo.sha256();
    this.rutaAlmacenamiento = nuevo.rutaAlmacenamiento();
    this.subidoPor = usuario;
    this.subidoEn = ahora;
  }

  public UUID getId() {
    return id;
  }

  public UUID getTipoDocumentoId() {
    return tipoDocumentoId;
  }
}
