package dev.tramia.procedimiento.dto;

import java.util.List;
import java.util.UUID;

/**
 * Lo que hace falta para pintar y entender un expediente de una versión de un procedimiento.
 *
 * @param version el número de la versión
 */
public record DefinicionProcedimiento(
    String codigo,
    String nombre,
    UUID versionId,
    int version,
    List<DefinicionFase> fases,
    List<DefinicionTransicion> transiciones,
    List<DefinicionTipoDocumento> tiposDocumento) {}
