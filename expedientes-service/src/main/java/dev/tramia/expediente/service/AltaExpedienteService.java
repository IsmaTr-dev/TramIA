package dev.tramia.expediente.service;

import dev.tramia.auditoria.AccionAuditoria;
import dev.tramia.auditoria.Auditoria;
import dev.tramia.comun.Actor;
import dev.tramia.comun.CodigoError;
import dev.tramia.comun.ErrorDominio;
import dev.tramia.expediente.dto.AltaExpediente;
import dev.tramia.expediente.dto.NuevoDocumento;
import dev.tramia.expediente.dto.ResultadoOperacion;
import dev.tramia.expediente.internal.AccesoExpedientes;
import dev.tramia.expediente.internal.Comprobaciones;
import dev.tramia.expediente.internal.Escrituras;
import dev.tramia.expediente.internal.Formularios;
import dev.tramia.expediente.internal.Instantaneas;
import dev.tramia.expediente.internal.Numeracion;
import dev.tramia.expediente.internal.Requisitos;
import dev.tramia.expediente.model.Documento;
import dev.tramia.expediente.model.Expediente;
import dev.tramia.expediente.model.ExpedienteFase;
import dev.tramia.expediente.model.Interesado;
import dev.tramia.expediente.repository.DocumentoRepository;
import dev.tramia.expediente.repository.ExpedienteFaseRepository;
import dev.tramia.expediente.repository.ExpedienteRepository;
import dev.tramia.expediente.repository.InteresadoRepository;
import dev.tramia.procedimiento.model.TipoDocumento;
import dev.tramia.procedimiento.repository.FaseRepository;
import dev.tramia.procedimiento.repository.ProcedimientoVersionRepository;
import dev.tramia.procedimiento.repository.TransicionRepository;
import java.time.Clock;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** El alta de expedientes. */
@Service
public class AltaExpedienteService {

  private final ExpedienteRepository expedientes;
  private final InteresadoRepository interesados;
  private final ExpedienteFaseRepository fasesDeExpediente;
  private final DocumentoRepository documentos;
  private final ProcedimientoVersionRepository versiones;
  private final FaseRepository fases;
  private final TransicionRepository transiciones;
  private final Requisitos requisitos;
  private final Numeracion numeracion;
  private final Comprobaciones comprobaciones;
  private final Instantaneas instantaneas;
  private final Escrituras escrituras;
  private final Auditoria auditoria;
  private final Clock reloj;

  AltaExpedienteService(
      ExpedienteRepository expedientes,
      InteresadoRepository interesados,
      ExpedienteFaseRepository fasesDeExpediente,
      DocumentoRepository documentos,
      ProcedimientoVersionRepository versiones,
      FaseRepository fases,
      TransicionRepository transiciones,
      Requisitos requisitos,
      Numeracion numeracion,
      Comprobaciones comprobaciones,
      Instantaneas instantaneas,
      Escrituras escrituras,
      Auditoria auditoria,
      Clock reloj) {
    this.expedientes = expedientes;
    this.interesados = interesados;
    this.fasesDeExpediente = fasesDeExpediente;
    this.documentos = documentos;
    this.versiones = versiones;
    this.fases = fases;
    this.transiciones = transiciones;
    this.requisitos = requisitos;
    this.numeracion = numeracion;
    this.comprobaciones = comprobaciones;
    this.instantaneas = instantaneas;
    this.escrituras = escrituras;
    this.auditoria = auditoria;
    this.reloj = reloj;
  }

  /** Crea el expediente en la fase inicial. Exige lo mismo que la transición que sale de ella. */
  @Transactional
  public ResultadoOperacion crear(AltaExpediente alta, Actor actor, String clave) {
    return escrituras.unaSolaVez(actor, clave, "ALTA", alta, () -> darDeAlta(alta, actor));
  }

  private ResultadoOperacion darDeAlta(AltaExpediente alta, Actor actor) {
    var version =
        versiones
            .vigente(alta.procedimiento())
            .orElseThrow(() ->
                new ErrorDominio(
                    CodigoError.NO_ENCONTRADO,
                    "No existe el procedimiento " + alta.procedimiento()));
    var inicial =
        fases.findFirstByProcedimientoVersionIdOrderByOrden(version.getId()).orElseThrow();

    comprobaciones.interesado(alta.interesado());
    var datos = Formularios.sinVacios(alta.datos());
    comprobaciones.valores(inicial, datos, datos, Map.of());

    var nuevos = alta.documentos() == null ? List.<NuevoDocumento>of() : alta.documentos();
    var tiposAportados =
        nuevos.stream().map(nuevo -> comprobaciones.documento(inicial, nuevo)).toList();
    var aportados = tiposAportados.stream().map(TipoDocumento::getId).collect(Collectors.toSet());
    for (var transicion : transiciones.findByFaseOrigenId(inicial.getId())) {
      Comprobaciones.nadaPendiente(requisitos.de(inicial, transicion, datos, aportados));
    }

    var ahora = reloj.instant();
    var numero = numeracion.siguiente(alta.procedimiento(), version.getProcedimientoId());
    var expediente =
        expedientes.save(
            new Expediente(numero, version.getId(), inicial.getId(), actor.usuario(), ahora));
    var interesado = interesados.save(new Interesado(expediente.getId(), alta.interesado()));
    var fase =
        fasesDeExpediente.save(
            new ExpedienteFase(expediente.getId(), inicial.getId(), datos, ahora));

    var registrados = new ArrayList<Map<String, Object>>();
    for (var i = 0; i < nuevos.size(); i++) {
      var nuevo = nuevos.get(i);
      documentos.save(
          new Documento(
              fase.getId(), tiposAportados.get(i).getId(), nuevo, actor.usuario(), ahora));
      registrados.add(instantaneas.de(nuevo));
    }

    var creado = new LinkedHashMap<String, Object>();
    creado.put("numero", numero);
    creado.put("fase", inicial.getCodigo());
    creado.put("interesado", instantaneas.de(interesado.datos()));
    creado.put("datos", datos);
    creado.put("documentos", registrados);
    auditoria.registrar(expediente.getId(), actor, AccionAuditoria.ALTA, null, creado);

    return AccesoExpedientes.resultado(expediente, inicial, null);
  }
}
