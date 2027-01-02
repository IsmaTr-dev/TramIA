package dev.tramia.expediente.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.multipart.MultipartFile;

/**
 * Los campos del formulario {@code multipart} con el que se sube un documento.
 *
 * @param version la del expediente que se vio
 */
public record DocumentoPeticion(
    @NotNull Integer version,
    @NotBlank String tipo,
    @NotNull @Schema(type = "string", format = "binary") MultipartFile fichero) {}
