package dev.tramia.expediente.dto;

import dev.tramia.expediente.model.Sexo;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

public record DatosInteresado(
    String nif,
    String nombre,
    String apellidos,
    Sexo sexo,
    UUID provinciaId,
    String municipio,
    String codigoPostal,
    String calle,
    String numero,
    @Schema(types = {"string", "null"}) String piso,
    @Schema(types = {"string", "null"}) String letra,
    String email,
    @Schema(types = {"string", "null"}) String telefono) {}
