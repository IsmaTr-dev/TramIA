package dev.tramia;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

class UsuariosBaseDatosTest extends IntegracionTest {

  @Autowired JdbcTemplate jdbc;

  @Test
  void lasTablasSonDelUsuarioDeMigraciones() {
    var dueno =
        jdbc.queryForObject(
            "select tableowner from pg_tables where schemaname = 'expedientes' and tablename = 'flyway_schema_history'",
            String.class);

    assertThat(dueno).isEqualTo("expedientes_admin");
  }

  @Test
  void laAplicacionNoPuedeCrearTablas() {
    assertThatThrownBy(() -> jdbc.execute("create table intrusa (id int)"))
        .hasStackTraceContaining("permission denied");
  }
}
