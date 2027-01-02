package dev.tramia.seguridad;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class ClavesTest {

  @Test
  void reconoceACadaLlamante() {
    var claves = new Claves("una", "dos", "tres");

    assertThat(claves.llamante("una")).contains(Llamante.FRONTEND);
    assertThat(claves.llamante("dos")).contains(Llamante.IA);
    assertThat(claves.llamante("tres")).contains(Llamante.MCP);
    assertThat(claves.llamante("cuatro")).isEmpty();
    assertThat(claves.llamante("")).isEmpty();
  }

  @Test
  void noAdmiteQueFalteNinguna() {
    assertThatThrownBy(() -> new Claves("una", " ", "tres"))
        .hasMessageContaining("CLAVE_EXPEDIENTES_IA");
    assertThatThrownBy(() -> new Claves(null, "dos", "tres"))
        .hasMessageContaining("CLAVE_EXPEDIENTES_FRONTEND");
  }

  @Test
  void noAdmiteDosIguales() {
    assertThatThrownBy(() -> new Claves("una", "dos", "una")).hasMessageContaining("distintas");
  }

  @Test
  void noMuestraLasClaves() {
    assertThat(new Claves("secreta-1", "secreta-2", "secreta-3").toString())
        .doesNotContain("secreta");
  }
}
