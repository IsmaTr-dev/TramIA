package dev.tramia.procedimiento;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface ProvinciaRepository extends Repository<Provincia, UUID> {

  Optional<Provincia> findById(UUID id);
}
