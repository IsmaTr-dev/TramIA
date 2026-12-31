package dev.tramia.idempotencia;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

interface ClaveIdempotenciaRepository extends Repository<ClaveIdempotencia, UUID> {

  ClaveIdempotencia save(ClaveIdempotencia clave);

  Optional<ClaveIdempotencia> findByUsuarioAndClave(String usuario, String clave);
}
