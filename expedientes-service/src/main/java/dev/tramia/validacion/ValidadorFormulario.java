package dev.tramia.validacion;

import com.networknt.schema.Error;
import com.networknt.schema.InputFormat;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SchemaRegistryConfig;
import com.networknt.schema.SpecificationVersion;
import dev.tramia.comun.Fallo;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/** Comprueba los datos de una fase contra su JSON Schema. */
@Component
public class ValidadorFormulario {

  private final JsonMapper json;
  // Sin formatAssertionsEnabled, "format" no rechaza nada
  private final SchemaRegistry registro =
      SchemaRegistry.withDefaultDialect(
          SpecificationVersion.DRAFT_2020_12,
          builder ->
              builder.schemaRegistryConfig(
                  SchemaRegistryConfig.builder().formatAssertionsEnabled(true).build()));

  ValidadorFormulario(JsonMapper json) {
    this.json = json;
  }

  public ResultadoValidacion validar(String schema, Map<String, Object> datos) {
    List<Error> errores =
        registro
            .getSchema(schema, InputFormat.JSON)
            .validate(json.writeValueAsString(datos), InputFormat.JSON);

    var faltan =
        errores.stream()
            .filter(e -> "required".equals(e.getKeyword()))
            .map(e -> new Fallo(e.getProperty(), "es obligatorio"))
            .distinct()
            .toList();
    var erroneos =
        errores.stream()
            .filter(e -> !"required".equals(e.getKeyword()))
            .map(e -> new Fallo(campo(e), motivo(e.getKeyword())))
            .distinct()
            .toList();
    return new ResultadoValidacion(faltan, erroneos);
  }

  private static String campo(Error error) {
    var ruta = error.getInstanceLocation();
    if (ruta.getNameCount() > 0) {
      return ruta.getName(0);
    }
    // Los errores sobre el objeto, como un campo desconocido, lo nombran aparte
    return error.getProperty();
  }

  private static String motivo(String keyword) {
    return switch (keyword) {
      case "type" -> "el tipo del valor no es válido";
      case "format" -> "el formato no es válido";
      case "minimum", "maximum", "exclusiveMinimum" -> "está fuera del rango admitido";
      case "maxLength" -> "es demasiado largo";
      case "enum" -> "no es uno de los valores admitidos";
      case "additionalProperties" -> "no es un campo de este formulario";
      case "false", "not" -> "no se admite en este caso";
      default -> "no es válido (" + keyword + ")";
    };
  }
}
