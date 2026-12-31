package dev.tramia.expediente;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface InteresadoRepository extends Repository<Interesado, UUID> {

  Interesado save(Interesado interesado);

  Optional<Interesado> findByExpedienteId(UUID expedienteId);
}
