package dev.tramia;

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
  }
}
