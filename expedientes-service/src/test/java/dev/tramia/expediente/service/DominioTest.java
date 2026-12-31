package dev.tramia.expediente.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import dev.tramia.IntegracionTest;
import dev.tramia.comun.Actor;
import dev.tramia.comun.CodigoError;
import dev.tramia.comun.ErrorDominio;
import java.util.UUID;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/** Utilidades comunes de los tests que usan las operaciones de dominio. */
abstract class DominioTest extends IntegracionTest {

  static final Actor ANA = Actor.manual("tramitadora-pruebas");

  @Autowired AltaExpedienteService altas;
  @Autowired EdicionExpedienteService ediciones;
  @Autowired TramitacionService tramitacion;
  @Autowired JdbcTemplate jdbc;

  static String clave() {
    return UUID.randomUUID().toString();
  }

  UUID sevilla() {
    return jdbc.queryForObject("select id from provincia where codigo = '41'", UUID.class);
  }

  static ErrorDominio error(CodigoError codigo, ThrowingCallable operacion) {
    var error = catchThrowableOfType(ErrorDominio.class, operacion);
    assertThat(error).as("se esperaba " + codigo).isNotNull();
    assertThat(error.codigo()).isEqualTo(codigo);
    return error;
  }

  int contar(String tabla) {
    return jdbc.queryForObject("select count(*) from " + tabla, Integer.class);
  }

  int ultimoNumero() {
    return jdbc.queryForObject(
        "select coalesce(sum(ultimo), 0) from contador_expediente", Integer.class);
  }
}
