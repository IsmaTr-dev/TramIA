package dev.tramia.expediente.internal;

import static org.assertj.core.api.Assertions.assertThat;

import dev.tramia.Ejemplos;
import dev.tramia.comun.Fallo;
import dev.tramia.expediente.dto.DatosInteresado;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ValidadorInteresadoTest {

  private static final UUID SEVILLA = UUID.randomUUID();

  @Test
  void unInteresadoCompletoNoTieneFallos() {
    assertThat(ValidadorInteresado.validar(Ejemplos.interesado(SEVILLA), "41")).isEmpty();
  }

  @Test
  void senalaCadaCampoObligatorioQueFalta() {
    var vacio =
        new DatosInteresado("", " ", null, null, null, "", null, "", "", null, null, null, null);

    assertThat(ValidadorInteresado.validar(vacio, null))
        .extracting(Fallo::campo)
        .containsExactlyInAnyOrder(
            "nif",
            "nombre",
            "apellidos",
            "sexo",
            "provinciaId",
            "municipio",
            "codigoPostal",
            "calle",
            "numero",
            "email");
  }

  @Test
  void compruebaNifCodigoPostalEmailYTelefono() {
    var base = Ejemplos.interesado(SEVILLA);
    var erroneo =
        new DatosInteresado(
            "12345678A",
            base.nombre(),
            base.apellidos(),
            base.sexo(),
            SEVILLA,
            base.municipio(),
            "28001",
            base.calle(),
            base.numero(),
            null,
            null,
            "sin-arroba",
            "123");

    assertThat(ValidadorInteresado.validar(erroneo, "41"))
        .extracting(Fallo::campo)
        .containsExactlyInAnyOrder("nif", "codigoPostal", "email", "telefono");
  }

  @Test
  void unaProvinciaQueNoExisteEsUnFallo() {
    assertThat(ValidadorInteresado.validar(Ejemplos.interesado(SEVILLA), null))
        .extracting(Fallo::campo)
        .containsExactly("provinciaId");
  }
}
