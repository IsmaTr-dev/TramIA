package dev.tramia.comun;

import java.util.List;

/** Una regla del dominio impide la operación. */
public class ErrorDominio extends RuntimeException {

  private final CodigoError codigo;
  private final transient List<Fallo> campos;
  private final transient List<String> documentos;

  public ErrorDominio(
      CodigoError codigo, String mensaje, List<Fallo> campos, List<String> documentos) {
    super(mensaje);
    this.codigo = codigo;
    this.campos = List.copyOf(campos);
    this.documentos = List.copyOf(documentos);
  }

  public ErrorDominio(CodigoError codigo, String mensaje) {
    this(codigo, mensaje, List.of(), List.of());
  }

  public ErrorDominio(CodigoError codigo, String mensaje, List<Fallo> campos) {
    this(codigo, mensaje, campos, List.of());
  }

  public CodigoError codigo() {
    return codigo;
  }

  public List<Fallo> campos() {
    return campos;
  }

  /** Códigos de los tipos de documento que faltan o no se admiten. */
  public List<String> documentos() {
    return documentos;
  }
}
