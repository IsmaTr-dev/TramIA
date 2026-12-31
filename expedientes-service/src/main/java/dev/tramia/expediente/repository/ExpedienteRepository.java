package dev.tramia.expediente.repository;

import dev.tramia.expediente.model.Expediente;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface ExpedienteRepository extends Repository<Expediente, UUID> {

  Expediente save(Expediente expediente);

  Optional<Expediente> findById(UUID id);

  boolean existsById(UUID id);

  /**
   * Bloqueo optimista: sube la versión solo si sigue siendo la que vio quien pide el cambio. La
   * fila queda reservada hasta el final de la transacción, así que de dos ediciones simultáneas la
   * segunda espera y no encuentra ya su versión.
   *
   * @return 0 si el expediente no existe o su versión es otra
   */
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      """
      update Expediente e
      set e.version = e.version + 1, e.actualizadoPor = :usuario, e.actualizadoEn = :ahora
      where e.id = :id and e.version = :versionEsperada
      """)
  int tomarVersion(UUID id, int versionEsperada, String usuario, Instant ahora);
}
