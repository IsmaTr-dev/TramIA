package dev.tramia.comun;

/** Qué campo falla y por qué. El motivo lo leen personas y, más adelante, el asistente. */
public record Fallo(String campo, String motivo) {

  /** El mismo fallo, diciendo a qué parte de la petición pertenece el campo. */
  public Fallo en(String seccion) {
    return new Fallo(seccion + "." + campo, motivo);
  }
}
