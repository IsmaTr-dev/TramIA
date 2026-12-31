package dev.tramia.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class OpenApiConfig {

  @Bean
  OpenAPI contrato() {
    return new OpenAPI()
        .info(
            new Info()
                .title("TramIA: expedientes-service")
                .version("0.1.0")
                .description("API de tramitación de expedientes"));
  }
}
