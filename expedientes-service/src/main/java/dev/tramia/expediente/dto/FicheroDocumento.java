package dev.tramia.expediente.dto;

/** Lo necesario para entregar el fichero. No sale en ninguna respuesta. */
public record FicheroDocumento(
    String nombre, String tipoMime, long tamanoBytes, String rutaAlmacenamiento) {}
