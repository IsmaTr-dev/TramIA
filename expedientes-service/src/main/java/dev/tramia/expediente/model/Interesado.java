package dev.tramia.expediente.model;

import dev.tramia.expediente.dto.DatosInteresado;
import dev.tramia.validacion.Nif;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UuidGenerator;
import org.hibernate.type.SqlTypes;

@Entity
public class Interesado {

  @Id
  @GeneratedValue
  @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
  private UUID id;

  private UUID expedienteId;
  private String nif;
  private String nombre;
  private String apellidos;

  @Enumerated(EnumType.STRING)
  @JdbcTypeCode(SqlTypes.VARCHAR)
  private Sexo sexo;

  private UUID provinciaId;
  private String municipio;

  @JdbcTypeCode(SqlTypes.CHAR)
  @Column(length = 5)
  private String codigoPostal;

  private String calle;
  private String numero;
  private String piso;
  private String letra;
  private String email;
  private String telefono;

  protected Interesado() {}

  public Interesado(UUID expedienteId, DatosInteresado datos) {
    this.expedienteId = expedienteId;
    cambiar(datos);
  }

  /** Recibe datos ya validados. */
  public void cambiar(DatosInteresado datos) {
    nif = Nif.normalizar(datos.nif());
    nombre = datos.nombre().strip();
    apellidos = datos.apellidos().strip();
    sexo = datos.sexo();
    provinciaId = datos.provinciaId();
    municipio = datos.municipio().strip();
    codigoPostal = datos.codigoPostal();
    calle = datos.calle().strip();
    numero = datos.numero().strip();
    piso = opcional(datos.piso());
    letra = opcional(datos.letra());
    email = datos.email().strip();
    telefono = opcional(datos.telefono());
  }

  public DatosInteresado datos() {
    return new DatosInteresado(
        nif,
        nombre,
        apellidos,
        sexo,
        provinciaId,
        municipio,
        codigoPostal,
        calle,
        numero,
        piso,
        letra,
        email,
        telefono);
  }

  private static String opcional(String valor) {
    return valor == null || valor.isBlank() ? null : valor.strip();
  }
}
