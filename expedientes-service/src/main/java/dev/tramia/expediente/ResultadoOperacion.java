package dev.tramia.expediente;

import java.util.UUID;

/**
 * Cómo queda el expediente tras una escritura. Se guarda para repetir la respuesta a un reintento.
 *
 * @param documentoId solo al registrar un documento
 */
public record ResultadoOperacion(
    UUID expedienteId, String numero, String fase, int version, UUID documentoId) {}
