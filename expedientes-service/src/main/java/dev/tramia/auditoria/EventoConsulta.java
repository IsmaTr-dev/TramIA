package dev.tramia.auditoria;

import dev.tramia.comun.Origen;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/** Un evento tal como se consulta. {@code antes} y {@code despues} llevan solo lo que cambia. */
public record EventoConsulta(
    UUID id,
    String usuario,
    Origen origen,
    AccionAuditoria accion,
    Map<String, Object> antes,
    Map<String, Object> despues,
    UUID aprobacionId,
    Instant creadoEn) {}
