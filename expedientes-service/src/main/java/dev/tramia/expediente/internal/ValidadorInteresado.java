package dev.tramia.expediente.internal;

import dev.tramia.comun.Fallo;
import dev.tramia.expediente.dto.DatosInteresado;
import dev.tramia.validacion.Nif;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Los datos del interesado son columnas fijas: se validan aquí y no con JSON Schema. */
public final class ValidadorInteresado {

  private static final Pattern CODIGO_POSTAL = Pattern.compile("\\d{5}");
  private static final Pattern EMAIL = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");
  private static final Pattern TELEFONO = Pattern.compile("\\d{9}");

  private ValidadorInteresado() {}

  /**
   * @param codigoProvincia el de la provincia elegida, o {@code null} si no existe
   */
  public static List<Fallo> validar(DatosInteresado datos, String codigoProvincia) {
    var fallos = new ArrayList<Fallo>();

    if (obligatorio(fallos, "nif", datos.nif()) && !Nif.esValido(Nif.normalizar(datos.nif()))) {
      fallos.add(new Fallo("nif", "el formato o la letra de control no son válidos"));
    }
    obligatorio(fallos, "nombre", datos.nombre());
    obligatorio(fallos, "apellidos", datos.apellidos());
    if (datos.sexo() == null) {
      fallos.add(new Fallo("sexo", "es obligatorio"));
    }
    if (codigoProvincia == null) {
      fallos.add(new Fallo("provinciaId", "debe ser una provincia del catálogo"));
    }
    obligatorio(fallos, "municipio", datos.municipio());
    if (obligatorio(fallos, "codigoPostal", datos.codigoPostal())) {
      if (!CODIGO_POSTAL.matcher(datos.codigoPostal()).matches()) {
        fallos.add(new Fallo("codigoPostal", "debe tener 5 cifras"));
      } else if (codigoProvincia != null && !datos.codigoPostal().startsWith(codigoProvincia)) {
        fallos.add(new Fallo("codigoPostal", "no corresponde a la provincia"));
      }
    }
    obligatorio(fallos, "calle", datos.calle());
    obligatorio(fallos, "numero", datos.numero());
    if (obligatorio(fallos, "email", datos.email()) && !EMAIL.matcher(datos.email()).matches()) {
      fallos.add(new Fallo("email", "el formato no es válido"));
    }
    var telefono = datos.telefono();
    if (telefono != null && !telefono.isBlank() && !TELEFONO.matcher(telefono).matches()) {
      fallos.add(new Fallo("telefono", "debe tener 9 cifras"));
    }
    return fallos;
  }

  private static boolean obligatorio(List<Fallo> fallos, String campo, String valor) {
    if (valor == null || valor.isBlank()) {
      fallos.add(new Fallo(campo, "es obligatorio"));
      return false;
    }
    return true;
  }
}
