package dev.tramia.expediente.internal;

import dev.tramia.comun.Actor;
import dev.tramia.comun.CodigoError;
import dev.tramia.comun.ErrorDominio;
import dev.tramia.expediente.dto.ResultadoOperacion;
import dev.tramia.expediente.model.Documento;
import dev.tramia.expediente.model.Expediente;
import dev.tramia.expediente.model.ExpedienteFase;
import dev.tramia.expediente.repository.DocumentoRepository;
import dev.tramia.expediente.repository.ExpedienteFaseRepository;
import dev.tramia.expediente.repository.ExpedienteRepository;
import dev.tramia.procedimiento.model.Fase;
import dev.tramia.procedimiento.model.Transicion;
import dev.tramia.procedimiento.repository.FaseRepository;
import java.time.Clock;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** Cómo llegan los servicios a un expediente y a sus fases. */
@Component
public class AccesoExpedientes {

  private final ExpedienteRepository expedientes;
  private final ExpedienteFaseRepository fasesDeExpediente;
  private final DocumentoRepository documentos;
  private final FaseRepository fases;
  private final Requisitos requisitos;
  private final Clock reloj;

  AccesoExpedientes(
      ExpedienteRepository expedientes,
      ExpedienteFaseRepository fasesDeExpediente,
      DocumentoRepository documentos,
      FaseRepository fases,
      Requisitos requisitos,
      Clock reloj) {
    this.expedientes = expedientes;
    this.fasesDeExpediente = fasesDeExpediente;
    this.documentos = documentos;
    this.fases = fases;
    this.requisitos = requisitos;
    this.reloj = reloj;
  }

  public Expediente buscar(UUID expedienteId) {
    return expedientes.findById(expedienteId).orElseThrow(() -> noEncontrado(expedienteId));
  }

  /** El expediente, listo para cambiarlo: falla si ya no está en la versión que se vio. */
  public Expediente tomar(UUID expedienteId, int versionEsperada, Actor actor) {
    var tomadas =
        expedientes.tomarVersion(expedienteId, versionEsperada, actor.usuario(), reloj.instant());
    if (tomadas == 0) {
      throw expedientes.existsById(expedienteId)
          ? new ErrorDominio(
              CodigoError.CONFLICTO_VERSION,
              "El expediente ha cambiado desde la versión "
                  + versionEsperada
                  + ": hay que volver a cargarlo")
          : noEncontrado(expedienteId);
    }
    return buscar(expedienteId);
  }

  public Fase faseActual(Expediente expediente) {
    return fases.findById(expediente.getFaseActualId()).orElseThrow();
  }

  public Fase faseInicial(Expediente expediente) {
    return fases
        .findFirstByProcedimientoVersionIdOrderByOrden(expediente.getProcedimientoVersionId())
        .orElseThrow();
  }

  /** Lo que el expediente tiene guardado en una fase por la que ha pasado. */
  public ExpedienteFase datosDe(Expediente expediente, Fase fase) {
    return fasesDeExpediente
        .findByExpedienteIdAndFaseId(expediente.getId(), fase.getId())
        .orElseThrow();
  }

  public Requisitos.Pendientes pendientes(Expediente expediente, Fase fase, Transicion transicion) {
    var fila = datosDe(expediente, fase);
    var aportados =
        documentos.findByExpedienteFaseId(fila.getId()).stream()
            .map(Documento::getTipoDocumentoId)
            .collect(Collectors.toSet());
    return requisitos.de(fase, transicion, fila.getDatos(), aportados);
  }

  public static ResultadoOperacion resultado(Expediente expediente, Fase fase, UUID documentoId) {
    return new ResultadoOperacion(
        expediente.getId(),
        expediente.getNumero(),
        fase.getCodigo(),
        expediente.getVersion(),
        documentoId);
  }

  private static ErrorDominio noEncontrado(UUID expedienteId) {
    return new ErrorDominio(CodigoError.NO_ENCONTRADO, "No existe el expediente " + expedienteId);
  }
}
