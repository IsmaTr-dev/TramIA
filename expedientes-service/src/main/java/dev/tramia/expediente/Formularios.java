package dev.tramia.expediente;

import java.util.LinkedHashMap;
import java.util.Map;

final class Formularios {

  private Formularios() {}

  /** Un campo vacío es un campo que no se ha rellenado: no se guarda ni se valida. */
  static Map<String, Object> sinVacios(Map<String, Object> datos) {
    var limpios = new LinkedHashMap<String, Object>();
    if (datos != null) {
      datos.forEach((campo, valor) -> {
        if (valor != null && !(valor instanceof String texto && texto.isBlank())) {
          limpios.put(campo, valor);
        }
      });
    }
    return limpios;
  }
}
