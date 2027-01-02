package dev.tramia;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;

// Sin usuarios: se descarta el que Spring Security crearía por defecto
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class ExpedientesApplication {

  public static void main(String[] args) {
    SpringApplication.run(ExpedientesApplication.class, args);
  }
}
