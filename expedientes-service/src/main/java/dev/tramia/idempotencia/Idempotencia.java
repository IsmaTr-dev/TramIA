package dev.tramia.idempotencia;

import dev.tramia.comun.Actor;
import dev.tramia.comun.CodigoError;
import dev.tramia.comun.ErrorDominio;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

/** Hace que una misma escritura enviada dos veces se ejecute una sola. */
@Component
public class Idempotencia {

  // Claves ordenadas: el mismo contenido da siempre la misma huella
  private final JsonMapper json =
      JsonMapper.builder().enable(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS).build();

  private final ClaveIdempotenciaRepository claves;
  private final JdbcTemplate jdbc;
  private final Clock reloj;

  Idempotencia(ClaveIdempotenciaRepository claves, JdbcTemplate jdbc, Clock reloj) {
    this.claves = claves;
    this.jdbc = jdbc;
    this.reloj = reloj;
  }

  /**
   * Ejecuta la operación, o devuelve lo que devolvió la primera vez si la clave ya se usó. Debe
   * llamarse antes de comprobar la versión, para que un reintento no acabe en conflicto.
   */
  @Transactional(propagation = Propagation.MANDATORY)
  public <T> T ejecutar(
      Actor actor,
      String clave,
      String operacion,
      Object contenido,
      Class<T> tipo,
      Function<T, UUID> expedienteDe,
      Supplier<T> accion) {
    if (clave == null || clave.isBlank()) {
      throw new ErrorDominio(CodigoError.DATOS_NO_VALIDOS, "Falta la clave de idempotencia");
    }
    // Dos peticiones simultáneas con la misma clave esperan aquí la una a la otra
    jdbc.query(
        "select pg_advisory_xact_lock(hashtextextended(?, 0))",
        fila -> {},
        actor.usuario() + "\n" + clave);

    var huella = huella(List.of(operacion, contenido));
    var usada = claves.findByUsuarioAndClave(actor.usuario(), clave);
    if (usada.isPresent()) {
      if (!usada.get().getHuella().equals(huella)) {
        throw new ErrorDominio(
            CodigoError.CLAVE_REUTILIZADA, "La clave de idempotencia ya se usó con otro contenido");
      }
      return json.readValue(usada.get().getRespuesta(), tipo);
    }

    var resultado = accion.get();
    claves.save(
        new ClaveIdempotencia(
            actor.usuario(),
            clave,
            operacion,
            huella,
            expedienteDe.apply(resultado),
            json.writeValueAsString(resultado),
            reloj.instant()));
    return resultado;
  }

  private String huella(Object contenido) {
    try {
      var resumen =
          MessageDigest.getInstance("SHA-256")
              .digest(json.writeValueAsString(contenido).getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(resumen);
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }
}
