package dev.tramia.config;

import dev.tramia.comun.Actor;
import dev.tramia.comun.CodigoError;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.utils.SpringDocUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class OpenApiConfig {

  static {
    // El actor lo pone el servicio a partir de la clave: no es un parámetro de la API
    SpringDocUtils.getConfig().addRequestWrapperToIgnore(Actor.class);
  }

  @Bean
  OpenAPI contrato() {
    return new OpenAPI()
        .info(
            new Info()
                .title("TramIA: expedientes-service")
                .version("0.1.0")
                .description("API de tramitación de expedientes"))
        // Fijo, para que el contrato no cambie según dónde se genere
        .servers(List.of(new Server().url("http://localhost:8080")))
        .components(
            new Components()
                .addSecuritySchemes(
                    "clave", new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer")))
        .addSecurityItem(new SecurityRequirement().addList("clave"));
  }

  @Bean
  OpenApiCustomizer erroresYObligatorios() {
    return api -> {
      api.getComponents().addSchemas("Problema", problema());
      var error =
          new ApiResponse()
              .description("Error")
              .content(
                  new Content()
                      .addMediaType(
                          "application/problem+json",
                          new MediaType()
                              .schema(new Schema<>().$ref("#/components/schemas/Problema"))));
      api.getPaths()
          .values()
          .forEach(ruta ->
              ruta.readOperations()
                  .forEach(o -> o.getResponses().addApiResponse("default", error)));
      api.getComponents().getSchemas().values().forEach(OpenApiConfig::marcarObligatorios);
    };
  }

  /** Es obligatorio todo lo que no admite nulo. */
  private static void marcarObligatorios(Schema<?> esquema) {
    @SuppressWarnings("rawtypes")
    Map<String, Schema> propiedades = esquema.getProperties();
    if (propiedades == null || "Problema".equals(esquema.getName())) {
      return;
    }
    var obligatorias = new ArrayList<String>();
    propiedades.forEach((nombre, propiedad) -> {
      if (propiedad.getTypes() == null || !propiedad.getTypes().contains("null")) {
        obligatorias.add(nombre);
      }
    });
    esquema.setRequired(obligatorias.stream().sorted().toList());
  }

  private static Schema<?> problema() {
    var codigo = new StringSchema();
    codigo.setEnum(Arrays.stream(CodigoError.values()).map(Enum::name).toList());
    var problema =
        new Schema<>()
            .name("Problema")
            .type("object")
            .addProperty("type", new StringSchema())
            .addProperty("title", new StringSchema())
            .addProperty("status", new IntegerSchema())
            .addProperty("detail", new StringSchema())
            .addProperty("instance", new StringSchema())
            .addProperty("codigo", codigo)
            .addProperty(
                "campos",
                new ArraySchema().items(new Schema<>().$ref("#/components/schemas/Fallo")))
            .addProperty("documentos", new ArraySchema().items(new StringSchema()));
    problema.addType("object");
    problema.setRequired(List.of("campos", "codigo", "detail", "documentos", "status", "title"));
    return problema;
  }
}
