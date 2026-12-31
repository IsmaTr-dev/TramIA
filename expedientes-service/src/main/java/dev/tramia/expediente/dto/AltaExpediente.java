package dev.tramia.expediente.dto;

import java.util.List;
import java.util.Map;

/**
 * @param procedimiento código del procedimiento
 * @param datos formulario de la fase inicial
 */
public record AltaExpediente(
    String procedimiento,
    DatosInteresado interesado,
    Map<String, Object> datos,
    List<NuevoDocumento> documentos) {}
