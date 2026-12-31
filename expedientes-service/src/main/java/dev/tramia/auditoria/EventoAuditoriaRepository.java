package dev.tramia.auditoria;

import java.util.UUID;
import org.springframework.data.repository.Repository;

interface EventoAuditoriaRepository extends Repository<EventoAuditoria, UUID> {

  EventoAuditoria save(EventoAuditoria evento);
}
