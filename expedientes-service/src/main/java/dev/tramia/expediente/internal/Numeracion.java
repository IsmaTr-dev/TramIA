package dev.tramia.expediente.internal;

import java.time.Clock;
import java.time.Year;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Números consecutivos por procedimiento y año. A diferencia de una secuencia, el contador se
 * deshace con la transacción y no deja huecos.
 */
@Component
public class Numeracion {

  private final JdbcTemplate jdbc;
  private final Clock reloj;

  Numeracion(JdbcTemplate jdbc, Clock reloj) {
    this.jdbc = jdbc;
    this.reloj = reloj;
  }

  public String siguiente(String codigo, UUID procedimientoId) {
    var anio = Year.now(reloj).getValue();
    var numero =
        jdbc.queryForObject(
            """
            insert into contador_expediente (procedimiento_id, anio, ultimo) values (?, ?, 1)
            on conflict (procedimiento_id, anio)
              do update set ultimo = contador_expediente.ultimo + 1
            returning ultimo
            """,
            Integer.class,
            procedimientoId,
            anio);
    return "%s-%d-%06d".formatted(codigo, anio, numero);
  }
}
