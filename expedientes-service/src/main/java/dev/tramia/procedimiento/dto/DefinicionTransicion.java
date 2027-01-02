package dev.tramia.procedimiento.dto;

import java.util.List;

public record DefinicionTransicion(
    String origen, String destino, boolean exigeFormulario, List<String> documentosRequeridos) {}
