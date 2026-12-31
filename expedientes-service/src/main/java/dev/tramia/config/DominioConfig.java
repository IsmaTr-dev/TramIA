package dev.tramia.config;

import java.time.Clock;
import java.time.ZoneId;
import org.hibernate.cfg.MappingSettings;
import org.hibernate.type.format.jackson.Jackson3JsonFormatMapper;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

@Configuration
class DominioConfig {

  /** El año del número de expediente es el de España. */
  @Bean
  Clock reloj() {
    return Clock.system(ZoneId.of("Europe/Madrid"));
  }

  /** Los importes se leen de las columnas JSONB como decimales exactos, no como coma flotante. */
  @Bean
  HibernatePropertiesCustomizer jsonConDecimalesExactos() {
    var json =
        JsonMapper.builder().enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS).build();
    return propiedades ->
        propiedades.put(MappingSettings.JSON_FORMAT_MAPPER, new Jackson3JsonFormatMapper(json));
  }
}
