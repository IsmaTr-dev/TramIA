package dev.tramia.expediente.repository;

import dev.tramia.expediente.model.ExpedienteFase;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface ExpedienteFaseRepository extends Repository<ExpedienteFase, UUID> {

  ExpedienteFase save(ExpedienteFase fase);

  Optional<ExpedienteFase> findByExpedienteIdAndFaseId(UUID expedienteId, UUID faseId);
}
