package dev.tramia.expediente.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * @param version la que hay que enviar al modificarlo
 */
public record DetalleExpediente(
    UUID id,
    String numero,
    UUID procedimientoVersionId,
    String faseActual,
    int version,
    String creadoPor,
    Instant creadoEn,
    String actualizadoPor,
    Instant actualizadoEn,
    DatosInteresado interesado,
    List<FaseRecorrida> fases,
    List<DocumentoAportado> documentos) {}
