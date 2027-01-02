package dev.tramia.procedimiento.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;

/**
 * @param formulario JSON Schema, o {@code null} si la fase no tiene
 * @param documentosPermitidos códigos de los tipos que se pueden subir
 */
public record DefinicionFase(
    String codigo,
    String nombre,
    int orden,
    @Schema(types = {"object", "null"}) Map<String, Object> formulario,
    List<String> documentosPermitidos) {}
