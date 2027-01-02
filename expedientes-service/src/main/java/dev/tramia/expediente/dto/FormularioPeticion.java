package dev.tramia.expediente.dto;

import jakarta.validation.constraints.NotNull;
import java.util.Map;

/**
 * @param version la del expediente que se vio
 */
public record FormularioPeticion(@NotNull Integer version, @NotNull Map<String, Object> datos) {}
