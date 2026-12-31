package dev.tramia.procedimiento.repository;

import dev.tramia.procedimiento.model.Transicion;
import java.util.List;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface TransicionRepository extends Repository<Transicion, UUID> {

  List<Transicion> findByFaseOrigenId(UUID faseOrigenId);
}
