package dev.tramia.expediente.internal;

import dev.tramia.comun.Actor;
import dev.tramia.expediente.dto.ResultadoOperacion;
import dev.tramia.idempotencia.Idempotencia;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;

/** El camino común de toda escritura: con clave de idempotencia. */
@Component
public class Escrituras {

  private final Idempotencia idempotencia;

  Escrituras(Idempotencia idempotencia) {
    this.idempotencia = idempotencia;
  }

  public ResultadoOperacion unaSolaVez(
      Actor actor,
      String clave,
      String operacion,
      Object contenido,
      Supplier<ResultadoOperacion> accion) {
    return idempotencia.ejecutar(
        actor,
        clave,
        operacion,
        contenido,
        ResultadoOperacion.class,
        ResultadoOperacion::expedienteId,
        accion);
  }
}
