package dev.tramia.auditoria;

import dev.tramia.comun.Origen;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/** Un evento tal como se consulta. {@code antes} y {@code despues} llevan solo lo que cambia. */
public record EventoConsulta(
    UUID id,
    String usuario,
    Origen origen,
    AccionAuditoria accion,
    @Schema(types = {"object", "null"}) Map<String, Object> antes,
    @Schema(types = {"object", "null"}) Map<String, Object> despues,
    @Schema(
            types = {"string", "null"},
            format = "uuid")
        UUID aprobacionId,
    Instant creadoEn) {}
