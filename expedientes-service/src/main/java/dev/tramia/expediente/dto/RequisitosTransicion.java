package dev.tramia.expediente.dto;

import dev.tramia.comun.Fallo;
import java.util.List;

/**
 * Lo que falta para pasar a una fase.
 *
 * @param documentos códigos de los tipos de documento sin aportar
 */
public record RequisitosTransicion(
    String faseDestino, List<Fallo> campos, List<String> documentos) {}
