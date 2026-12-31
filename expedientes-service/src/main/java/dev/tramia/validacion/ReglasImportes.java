package dev.tramia.validacion;

import dev.tramia.comun.Fallo;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Comparaciones entre importes, que JSON Schema no puede expresar. */
public final class ReglasImportes {

  private ReglasImportes() {}

  public static List<Fallo> comprobar(
      Map<String, Object> solicitud, Map<String, Object> resolucion) {
    var fallos = new ArrayList<Fallo>();
    if (supera(solicitud.get("importeSolicitado"), solicitud.get("presupuestoTotal"))) {
      fallos.add(new Fallo("importeSolicitado", "no puede superar el presupuesto total"));
    }
    if (supera(resolucion.get("importeConcedido"), solicitud.get("importeSolicitado"))) {
      fallos.add(new Fallo("importeConcedido", "no puede superar el importe solicitado"));
    }
    return fallos;
  }

  private static boolean supera(Object importe, Object limite) {
    // Lo que falta o no es un número ya lo señala el esquema
    return importe instanceof Number a
        && limite instanceof Number b
        && new BigDecimal(a.toString()).compareTo(new BigDecimal(b.toString())) > 0;
  }
}
