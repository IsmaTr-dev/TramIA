package dev.tramia.expediente.dto;

import java.time.Instant;
import java.util.UUID;

public record ResumenExpediente(
    UUID id,
    String numero,
    String nif,
    String nombre,
    String apellidos,
    String fase,
    Instant creadoEn) {}
