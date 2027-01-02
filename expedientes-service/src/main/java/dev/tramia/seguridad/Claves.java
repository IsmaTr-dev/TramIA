package dev.tramia.seguridad;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Optional;
import java.util.stream.Stream;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** La clave de cada llamante. Sin todas, o con dos iguales, el servicio no arranca. */
@ConfigurationProperties("tramia.claves")
record Claves(String frontend, String ia, String mcp) {

  Claves {
    obligatoria(frontend, "CLAVE_EXPEDIENTES_FRONTEND");
    obligatoria(ia, "CLAVE_EXPEDIENTES_IA");
    obligatoria(mcp, "CLAVE_EXPEDIENTES_MCP");
    if (Stream.of(frontend, ia, mcp).distinct().count() < 3) {
      throw new IllegalStateException("Las claves de acceso tienen que ser distintas");
    }
  }

  Optional<Llamante> llamante(String presentada) {
    // Se comparan todas y en tiempo constante, para no dar pistas por lo que se tarda
    var esFrontend = igual(frontend, presentada);
    var esIa = igual(ia, presentada);
    var esMcp = igual(mcp, presentada);
    if (esFrontend) {
      return Optional.of(Llamante.FRONTEND);
    }
    if (esIa) {
      return Optional.of(Llamante.IA);
    }
    return esMcp ? Optional.of(Llamante.MCP) : Optional.empty();
  }

  @Override
  public String toString() {
    return "Claves[ocultas]";
  }

  private static boolean igual(String clave, String presentada) {
    return MessageDigest.isEqual(
        clave.getBytes(StandardCharsets.UTF_8), presentada.getBytes(StandardCharsets.UTF_8));
  }

  private static void obligatoria(String clave, String variable) {
    if (clave == null || clave.isBlank()) {
      throw new IllegalStateException("Falta la variable de entorno " + variable);
    }
  }
}
