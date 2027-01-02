package dev.tramia.expediente.dto;

import jakarta.validation.constraints.NotNull;

/**
 * @param version la del expediente que se vio
 */
public record InteresadoPeticion(@NotNull Integer version, @NotNull DatosInteresado interesado) {}
