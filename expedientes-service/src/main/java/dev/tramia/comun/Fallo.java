package dev.tramia.comun;

/** Qué campo falla y por qué. El motivo lo leen personas y, más adelante, el asistente. */
public record Fallo(String campo, String motivo) {}
