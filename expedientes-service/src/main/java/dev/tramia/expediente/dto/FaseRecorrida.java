package dev.tramia.expediente.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.Map;

public record FaseRecorrida(
    String codigo,
    Map<String, Object> datos,
    Instant entradaEn,
    @Schema(
            types = {"string", "null"},
            format = "date-time")
        Instant cerradaEn,
    @Schema(types = {"string", "null"}) String cerradaPor) {}
