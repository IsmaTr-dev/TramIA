package dev.tramia;

import java.util.Map;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Llama al servicio por HTTP, como lo harán los demás módulos. */
public abstract class ApiTest extends IntegracionTest {

  protected static final JsonMapper JSON =
      JsonMapper.builder().enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS).build();

  @LocalServerPort protected int puerto;

  public record Respuesta(int estado, HttpHeaders cabeceras, byte[] cuerpo) {

    public JsonNode json() {
      return JSON.readTree(cuerpo);
    }

    public String codigo() {
      return json().path("codigo").asString();
    }
  }

  /**
   * @param clave clave de acceso, o {@code null} para no presentar ninguna
   * @param cuerpo objeto a enviar como JSON, partes de un {@code multipart} o {@code null}
   */
  protected Respuesta pedir(
      HttpMethod metodo, String ruta, String clave, Object cuerpo, Map<String, String> cabeceras) {
    var peticion =
        RestClient.create("http://localhost:" + puerto)
            .method(metodo)
            .uri(ruta)
            .headers(h -> {
              if (clave != null) {
                h.setBearerAuth(clave);
              }
              cabeceras.forEach(h::set);
            });
    if (cuerpo instanceof org.springframework.util.MultiValueMap<?, ?>) {
      peticion.contentType(MediaType.MULTIPART_FORM_DATA).body(cuerpo);
    } else if (cuerpo instanceof String texto) {
      peticion.contentType(MediaType.APPLICATION_JSON).body(texto);
    } else if (cuerpo != null) {
      peticion.contentType(MediaType.APPLICATION_JSON).body(JSON.writeValueAsString(cuerpo));
    }
    return peticion.exchange((solicitud, respuesta) ->
        new Respuesta(
            respuesta.getStatusCode().value(),
            respuesta.getHeaders(),
            respuesta.getBody().readAllBytes()));
  }

  protected Respuesta consultar(String ruta) {
    return pedir(HttpMethod.GET, ruta, CLAVE_FRONTEND, null, Map.of());
  }
}
