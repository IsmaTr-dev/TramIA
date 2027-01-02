package dev.tramia.expediente.dto;

/** Los filtros vacíos no cuentan; los demás se cumplen todos a la vez. */
public record FiltroExpedientes(String numero, String nif, String nombre, String fase) {}
