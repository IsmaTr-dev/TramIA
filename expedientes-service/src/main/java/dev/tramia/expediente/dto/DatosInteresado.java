package dev.tramia.expediente.dto;

import dev.tramia.expediente.model.Sexo;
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
    String piso,
    String letra,
    String email,
    String telefono) {}
