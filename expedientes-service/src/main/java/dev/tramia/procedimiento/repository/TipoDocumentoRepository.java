package dev.tramia.procedimiento.repository;

import dev.tramia.procedimiento.model.TipoDocumento;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface TipoDocumentoRepository extends Repository<TipoDocumento, UUID> {

  Optional<TipoDocumento> findByCodigo(String codigo);

  List<TipoDocumento> findByIdIn(Iterable<UUID> ids);
}
