package dev.tramia.expediente.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;

/**
 * La parte {@code alta} de la petición.
 *
 * @param documentos el tipo de cada fichero, en el mismo orden en que llegan
 */
public record AltaPeticion(
    @NotBlank String procedimiento,
    @NotNull DatosInteresado interesado,
    @NotNull Map<String, Object> datos,
    @NotNull List<@NotNull @Valid TipoAportado> documentos) {}
