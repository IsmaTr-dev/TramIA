package dev.tramia.procedimiento.repository;

import dev.tramia.procedimiento.model.ProcedimientoVersion;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface ProcedimientoVersionRepository extends Repository<ProcedimientoVersion, UUID> {

  /** La versión con la que se crean hoy los expedientes. */
  @Query(
      """
      select v from ProcedimientoVersion v
      join Procedimiento p on p.id = v.procedimientoId
      where p.codigo = :codigo
      order by v.numero desc
      limit 1
      """)
  Optional<ProcedimientoVersion> vigente(String codigo);
}
