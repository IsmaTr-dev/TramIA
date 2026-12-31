package dev.tramia.expediente;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface ExpedienteRepository extends Repository<Expediente, UUID> {

  Expediente save(Expediente expediente);

  Optional<Expediente> findById(UUID id);
}
