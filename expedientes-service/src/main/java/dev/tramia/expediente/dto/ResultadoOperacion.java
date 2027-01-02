package dev.tramia.expediente.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

/**
 * Cómo queda el expediente tras una escritura. Se guarda para repetir la respuesta a un reintento.
 *
 * @param documentoId solo al registrar un documento
 */
public record ResultadoOperacion(
    UUID expedienteId,
    String numero,
    String fase,
    int version,
    @Schema(
            types = {"string", "null"},
            format = "uuid")
        UUID documentoId) {}
