package dev.tramia;

import dev.tramia.expediente.dto.AltaExpediente;
import dev.tramia.expediente.dto.DatosInteresado;
import dev.tramia.expediente.dto.NuevoDocumento;
import dev.tramia.expediente.model.Sexo;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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

  public static Map<String, Object> solicitud() {
    return new LinkedHashMap<>(
        Map.of(
            "titulo", "Huerto urbano",
            "descripcion", "Huerto comunitario en el barrio",
            "presupuestoTotal", 12000,
            "importeSolicitado", 8000.50,
            "fechaInicioPrevista", "2027-03-01"));
  }

  public static NuevoDocumento documento(String tipo) {
    return new NuevoDocumento(
        tipo,
        tipo.toLowerCase() + ".pdf",
        "application/pdf",
        1024,
        "a".repeat(64),
        "pruebas/" + tipo);
  }

  public static AltaExpediente alta(UUID provinciaId) {
    return new AltaExpediente(
        "SUB", interesado(provinciaId), solicitud(), List.of(documento("SOLICITUD_FIRMADA")));
  }
}
