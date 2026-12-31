package dev.tramia.expediente.repository;

import dev.tramia.expediente.model.Documento;
import java.util.List;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface DocumentoRepository extends Repository<Documento, UUID> {

  Documento save(Documento documento);

  List<Documento> findByExpedienteFaseId(UUID expedienteFaseId);
}
