package dev.tramia;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.MountableFile;

/** Un único PostgreSQL para todos los tests, con los mismos usuarios que Compose. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class IntegracionTest {

  protected static final String CLAVE_FRONTEND = "prueba-clave-frontend";
  protected static final String CLAVE_IA = "prueba-clave-ia";
  protected static final String CLAVE_MCP = "prueba-clave-mcp";

  // El mismo script de inicialización que usa Compose: los tests ven los permisos reales
  protected static final PostgreSQLContainer POSTGRES =
      new PostgreSQLContainer("postgres:18")
          .withDatabaseName("tramia")
          .withEnv("EXPEDIENTES_ADMIN_DB_PASSWORD", "test-admin")
          .withEnv("EXPEDIENTES_DB_PASSWORD", "test-expedientes")
          .withEnv("IA_DB_PASSWORD", "test-ia")
          .withCopyFileToContainer(
              MountableFile.forHostPath("../db/init/01-esquemas.sh", 0755),
              "/docker-entrypoint-initdb.d/01-esquemas.sh");

  protected static final Path DOCUMENTOS = directorioTemporal();

  private static Path directorioTemporal() {
    try {
      return Files.createTempDirectory("tramia-documentos");
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  static {
    // Se arranca una vez y lo detiene Testcontainers al terminar la JVM
    POSTGRES.start();
  }

  /** Conexión del dueño del esquema, para preparar datos que la aplicación no puede escribir. */
  protected static JdbcTemplate comoDueno() {
    return new JdbcTemplate(
        new DriverManagerDataSource(POSTGRES.getJdbcUrl(), "expedientes_admin", "test-admin"));
  }

  @DynamicPropertySource
  static void baseDeDatos(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
    registry.add("spring.datasource.username", () -> "expedientes");
    registry.add("spring.datasource.password", () -> "test-expedientes");
    registry.add("spring.flyway.user", () -> "expedientes_admin");
    registry.add("spring.flyway.password", () -> "test-admin");
    registry.add("tramia.claves.frontend", () -> CLAVE_FRONTEND);
    registry.add("tramia.claves.ia", () -> CLAVE_IA);
    registry.add("tramia.claves.mcp", () -> CLAVE_MCP);
    registry.add("tramia.documentos.directorio", () -> DOCUMENTOS.toString());
  }
}
