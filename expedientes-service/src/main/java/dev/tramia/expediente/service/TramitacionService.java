package dev.tramia.expediente.service;

import dev.tramia.auditoria.AccionAuditoria;
import dev.tramia.auditoria.Auditoria;
import dev.tramia.comun.Actor;
import dev.tramia.comun.CodigoError;
import dev.tramia.comun.ErrorDominio;
import dev.tramia.expediente.dto.RequisitosTransicion;
import dev.tramia.expediente.dto.ResultadoOperacion;
import dev.tramia.expediente.internal.AccesoExpedientes;
import dev.tramia.expediente.internal.Comprobaciones;
import dev.tramia.expediente.internal.Escrituras;
import dev.tramia.expediente.model.ExpedienteFase;
import dev.tramia.expediente.repository.ExpedienteFaseRepository;
import dev.tramia.procedimiento.model.Fase;
import dev.tramia.procedimiento.repository.FaseRepository;
import dev.tramia.procedimiento.repository.TransicionRepository;
import java.time.Clock;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** El recorrido de un expediente por las fases de su procedimiento. */
@Service
public class TramitacionService {

  private final AccesoExpedientes acceso;
  private final ExpedienteFaseRepository fasesDeExpediente;
  private final FaseRepository fases;
  private final TransicionRepository transiciones;
  private final Escrituras escrituras;
  private final Auditoria auditoria;
  private final Clock reloj;

  TramitacionService(
      AccesoExpedientes acceso,
      ExpedienteFaseRepository fasesDeExpediente,
      FaseRepository fases,
      TransicionRepository transiciones,
      Escrituras escrituras,
      Auditoria auditoria,
      Clock reloj) {
    this.acceso = acceso;
    this.fasesDeExpediente = fasesDeExpediente;
    this.fases = fases;
    this.transiciones = transiciones;
    this.escrituras = escrituras;
    this.auditoria = auditoria;
    this.reloj = reloj;
  }

  /** Lo que falta para cada transición que sale de la fase actual. */
  @Transactional(readOnly = true)
  public List<RequisitosTransicion> requisitosPendientes(UUID expedienteId) {
    var expediente = acceso.buscar(expedienteId);
    var actual = acceso.faseActual(expediente);
    return transiciones.findByFaseOrigenId(actual.getId()).stream()
        .map(transicion -> {
          var pendientes = acceso.pendientes(expediente, actual, transicion);
          return new RequisitosTransicion(
              fase(transicion.getFaseDestinoId()).getCodigo(),
              pendientes.campos(),
              pendientes.documentos());
        })
        .toList();
  }

  /** Pasa a la fase indicada si hay transición y no falta nada de lo que exige. */
  @Transactional
  public ResultadoOperacion avanzar(
      UUID expedienteId, String faseDestino, int versionEsperada, Actor actor, String clave) {
    return escrituras.unaSolaVez(
        actor,
        clave,
        "AVANZAR",
        Arrays.asList(expedienteId, faseDestino, versionEsperada),
        () -> {
          var expediente = acceso.tomar(expedienteId, versionEsperada, actor);
          var actual = acceso.faseActual(expediente);
          var salida =
              transiciones.findByFaseOrigenId(actual.getId()).stream()
                  .filter(t -> fase(t.getFaseDestinoId()).getCodigo().equals(faseDestino))
                  .findFirst()
                  .orElseThrow(() ->
                      new ErrorDominio(
                          CodigoError.TRANSICION_NO_PERMITIDA,
                          "No se puede pasar de " + actual.getCodigo() + " a " + faseDestino));
          Comprobaciones.nadaPendiente(acceso.pendientes(expediente, actual, salida));

          var destino = fase(salida.getFaseDestinoId());
          var ahora = reloj.instant();
          acceso.datosDe(expediente, actual).cerrar(actor.usuario(), ahora);
          fasesDeExpediente.save(
              new ExpedienteFase(expedienteId, destino.getId(), Map.of(), ahora));
          expediente.cambiarDeFase(destino.getId());
          auditoria.registrar(
              expedienteId,
              actor,
              AccionAuditoria.FASE_AVANZADA,
              Map.of("fase", actual.getCodigo()),
              Map.of("fase", destino.getCodigo()));
          return AccesoExpedientes.resultado(expediente, destino, null);
        });
  }

  private Fase fase(UUID id) {
    return fases.findById(id).orElseThrow();
  }
}
