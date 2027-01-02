package dev.tramia;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

/** Cuerpos de petición sintéticos para los tests de la API. */
public final class Peticiones {

  private Peticiones() {}

  public static byte[] pdf(String texto) {
    return ("%PDF-1.7\n" + texto).getBytes(StandardCharsets.UTF_8);
  }

  public static String clave() {
    return UUID.randomUUID().toString();
  }

  /** La parte {@code alta} de un expediente completo, con los documentos de esos tipos. */
  public static Map<String, Object> alta(UUID provinciaId, String... tipos) {
    var alta = new LinkedHashMap<String, Object>();
    alta.put("procedimiento", "SUB");
    alta.put("interesado", Ejemplos.interesado(provinciaId));
    alta.put("datos", Ejemplos.solicitud());
    alta.put("documentos", List.of(tipos).stream().map(tipo -> Map.of("tipo", tipo)).toList());
    return alta;
  }

  public static MultiValueMap<String, Object> multipartAlta(Object alta, byte[]... ficheros) {
    var partes = new LinkedMultiValueMap<String, Object>();
    var cabeceras = new HttpHeaders();
    cabeceras.setContentType(MediaType.APPLICATION_JSON);
    partes.add("alta", new HttpEntity<>(ApiTest.JSON.writeValueAsString(alta), cabeceras));
    for (var i = 0; i < ficheros.length; i++) {
      partes.add("ficheros", fichero("fichero" + i + ".pdf", ficheros[i]));
    }
    return partes;
  }

  public static MultiValueMap<String, Object> multipartDocumento(
      int version, String tipo, String nombre, byte[] contenido) {
    var partes = new LinkedMultiValueMap<String, Object>();
    partes.add("version", String.valueOf(version));
    partes.add("tipo", tipo);
    partes.add("fichero", fichero(nombre, contenido));
    return partes;
  }

  private static ByteArrayResource fichero(String nombre, byte[] contenido) {
    return new ByteArrayResource(contenido) {
      @Override
      public String getFilename() {
        return nombre;
      }
    };
  }
}
