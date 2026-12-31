package dev.tramia.expediente;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface ExpedienteFaseRepository extends Repository<ExpedienteFase, UUID> {

  ExpedienteFase save(ExpedienteFase fase);

  Optional<ExpedienteFase> findByExpedienteIdAndFaseId(UUID expedienteId, UUID faseId);
}
