package dev.tramia.expediente.dto;

import java.time.Instant;
import java.util.Map;

public record FaseRecorrida(
    String codigo,
    Map<String, Object> datos,
    Instant entradaEn,
    Instant cerradaEn,
    String cerradaPor) {}
