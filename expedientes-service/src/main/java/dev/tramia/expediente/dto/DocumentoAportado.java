package dev.tramia.expediente.dto;

import java.time.Instant;
import java.util.UUID;

public record DocumentoAportado(
    UUID id,
    String fase,
    String tipo,
    String nombre,
    String tipoMime,
    long tamanoBytes,
    String sha256,
    String subidoPor,
    Instant subidoEn) {}
