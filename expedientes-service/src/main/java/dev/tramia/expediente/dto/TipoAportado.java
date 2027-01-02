package dev.tramia.expediente.dto;

import jakarta.validation.constraints.NotBlank;

public record TipoAportado(@NotBlank String tipo) {}
