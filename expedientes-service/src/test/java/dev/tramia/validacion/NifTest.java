package dev.tramia.validacion;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class NifTest {

  @ParameterizedTest
  @ValueSource(strings = {"12345678Z", "00000000T", "X1234567L", "Y1234567X", "Z1234567R"})
  void aceptaDniYNieConSuLetra(String nif) {
    assertThat(Nif.esValido(nif)).isTrue();
  }

  @ParameterizedTest
  @ValueSource(strings = {"12345678A", "X1234567A", "1234567L", "B12345678", "ABCDEFGHI", ""})
  void rechazaLetraOFormatoIncorrectos(String nif) {
    assertThat(Nif.esValido(nif)).isFalse();
  }

  @ParameterizedTest
  @ValueSource(strings = {" 12345678z ", "12.345.678-Z", "12345678 Z"})
  void normalizaAntesDeGuardar(String escrito) {
    assertThat(Nif.normalizar(escrito)).isEqualTo("12345678Z");
  }
}
