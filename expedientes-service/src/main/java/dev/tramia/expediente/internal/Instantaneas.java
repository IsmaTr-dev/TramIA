package dev.tramia.expediente.internal;

import dev.tramia.expediente.dto.DatosInteresado;
import dev.tramia.expediente.dto.NuevoDocumento;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/** Cómo se anota cada cosa en la auditoría. */
@Component
public class Instantaneas {

  private final JsonMapper json;

  Instantaneas(JsonMapper json) {
    this.json = json;
  }

  public Map<String, Object> de(DatosInteresado interesado) {
    return json.convertValue(interesado, new TypeReference<LinkedHashMap<String, Object>>() {});
  }

  public Map<String, Object> de(NuevoDocumento documento) {
    return Map.of(
        "tipo", documento.tipo(),
        "nombre", documento.nombreOriginal(),
        "sha256", documento.sha256());
  }
}
