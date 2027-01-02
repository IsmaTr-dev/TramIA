package dev.tramia.almacen;

import java.nio.file.Path;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.unit.DataSize;

@Configuration
class AlmacenConfig {

  @Bean
  AlmacenDocumentos almacenDocumentos(
      @Value("${tramia.documentos.directorio}") Path directorio,
      @Value("${spring.servlet.multipart.max-file-size}") DataSize maximo) {
    return new AlmacenEnDisco(directorio, maximo.toBytes());
  }
}
