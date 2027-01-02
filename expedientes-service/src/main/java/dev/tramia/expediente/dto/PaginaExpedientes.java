package dev.tramia.expediente.dto;

import java.util.List;

/**
 * @param page empieza en 0
 * @param total cuántos cumplen los filtros, en todas las páginas
 */
public record PaginaExpedientes(
    List<ResumenExpediente> contenido, int page, int size, long total) {}
