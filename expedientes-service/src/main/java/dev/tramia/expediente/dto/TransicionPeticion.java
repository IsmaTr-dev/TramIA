package dev.tramia.expediente.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * @param version la del expediente que se vio
 */
public record TransicionPeticion(@NotNull Integer version, @NotBlank String faseDestino) {}
