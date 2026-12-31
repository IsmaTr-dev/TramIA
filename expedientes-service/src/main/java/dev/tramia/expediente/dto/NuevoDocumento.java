package dev.tramia.expediente.dto;

/** Un fichero ya almacenado, pendiente de registrar en el expediente. */
public record NuevoDocumento(
    String tipo,
    String nombreOriginal,
    String tipoMime,
    long tamanoBytes,
    String sha256,
    String rutaAlmacenamiento) {}
