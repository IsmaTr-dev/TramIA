package dev.tramia.auditoria;

import dev.tramia.comun.Actor;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.TreeSet;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Deja constancia de cada cambio, siempre dentro de la transacción que lo hace. */
@Component
public class Auditoria {

  private final EventoAuditoriaRepository eventos;
  private final Clock reloj;

  Auditoria(EventoAuditoriaRepository eventos, Clock reloj) {
    this.eventos = eventos;
    this.reloj = reloj;
  }

  @Transactional(propagation = Propagation.MANDATORY)
  public void registrar(
      UUID expedienteId,
      Actor actor,
      AccionAuditoria accion,
      Map<String, Object> antes,
      Map<String, Object> despues) {
    eventos.save(new EventoAuditoria(expedienteId, actor, accion, antes, despues, reloj.instant()));
  }

  /** Registra solo los campos que cambian entre dos estados. */
  @Transactional(propagation = Propagation.MANDATORY)
  public void registrarCambios(
      UUID expedienteId,
      Actor actor,
      AccionAuditoria accion,
      Map<String, Object> antes,
      Map<String, Object> despues) {
    var campos = new TreeSet<>(antes.keySet());
    campos.addAll(despues.keySet());
    var previos = new LinkedHashMap<String, Object>();
    var nuevos = new LinkedHashMap<String, Object>();
    for (var campo : campos) {
      if (!iguales(antes.get(campo), despues.get(campo))) {
        previos.put(campo, antes.get(campo));
        nuevos.put(campo, despues.get(campo));
      }
    }
    registrar(expedienteId, actor, accion, previos, nuevos);
  }

  private static boolean iguales(Object a, Object b) {
    // Un mismo número puede llegar como Integer o como BigDecimal según de dónde venga
    if (a instanceof Number x && b instanceof Number y) {
      return new java.math.BigDecimal(x.toString())
              .compareTo(new java.math.BigDecimal(y.toString()))
          == 0;
    }
    return Objects.equals(a, b);
  }
}
