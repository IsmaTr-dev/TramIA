package dev.tramia.validacion;

import java.util.Locale;
import java.util.regex.Pattern;

/** NIF y NIE de personas físicas. */
public final class Nif {

  private static final String LETRAS = "TRWAGMYFPDXBNJZSQVHLCKE";
  private static final Pattern FORMATO = Pattern.compile("([XYZ]\\d{7}|\\d{8})[A-Z]");

  private Nif() {}

  public static String normalizar(String nif) {
    return nif == null ? "" : nif.replaceAll("[\\s.\\-]", "").toUpperCase(Locale.ROOT);
  }

  public static boolean esValido(String nif) {
    if (nif == null || !FORMATO.matcher(nif).matches()) {
      return false;
    }
    var cuerpo = nif.substring(0, 8);
    // En un NIE, la X, Y o Z inicial cuenta como 0, 1 o 2
    var inicial = "XYZ".indexOf(cuerpo.charAt(0));
    if (inicial >= 0) {
      cuerpo = inicial + cuerpo.substring(1);
    }
    return LETRAS.charAt(Integer.parseInt(cuerpo) % 23) == nif.charAt(8);
  }
}
