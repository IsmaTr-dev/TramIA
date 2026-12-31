package dev.tramia.procedimiento.repository;

import dev.tramia.procedimiento.model.Fase;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface FaseRepository extends Repository<Fase, UUID> {

  Optional<Fase> findById(UUID id);

  Optional<Fase> findFirstByProcedimientoVersionIdOrderByOrden(UUID procedimientoVersionId);
}
