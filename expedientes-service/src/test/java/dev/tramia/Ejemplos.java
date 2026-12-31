package dev.tramia;

import dev.tramia.expediente.DatosInteresado;
import dev.tramia.expediente.Sexo;
import java.util.UUID;

/** Datos sintéticos para los tests. */
public final class Ejemplos {

  private Ejemplos() {}

  public static DatosInteresado interesado(UUID provinciaId) {
    return new DatosInteresado(
        "12345678Z",
        "Alex",
        "Ejemplo Ficticio",
        Sexo.MUJER,
        provinciaId,
        "Dos Hermanas",
        "41700",
        "Calle Inventada",
        "12",
        "3",
        "B",
        "alex@example.org",
        "600000000");
  }
}
