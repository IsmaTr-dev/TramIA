package dev.tramia.expediente.service;

import dev.tramia.auditoria.AccionAuditoria;
import dev.tramia.auditoria.Auditoria;
import dev.tramia.comun.Actor;
import dev.tramia.comun.CodigoError;
import dev.tramia.comun.ErrorDominio;
import dev.tramia.expediente.dto.DatosInteresado;
import dev.tramia.expediente.dto.NuevoDocumento;
import dev.tramia.expediente.dto.ResultadoOperacion;
import dev.tramia.expediente.internal.AccesoExpedientes;
import dev.tramia.expediente.internal.Comprobaciones;
import dev.tramia.expediente.internal.Escrituras;
import dev.tramia.expediente.internal.Formularios;
import dev.tramia.expediente.internal.Instantaneas;
import dev.tramia.expediente.model.Documento;
import dev.tramia.expediente.repository.DocumentoRepository;
import dev.tramia.expediente.repository.InteresadoRepository;
import java.time.Clock;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Los cambios dentro de la fase en la que está un expediente. */
@Service
public class EdicionExpedienteService {

  private static final String RESOLUCION = "RESOLUCION";

  private final AccesoExpedientes acceso;
  private final InteresadoRepository interesados;
  private final DocumentoRepository documentos;
  private final Comprobaciones comprobaciones;
  private final Instantaneas instantaneas;
  private final Escrituras escrituras;
  private final Auditoria auditoria;
  private final Clock reloj;

  EdicionExpedienteService(
      AccesoExpedientes acceso,
      InteresadoRepository interesados,
      DocumentoRepository documentos,
      Comprobaciones comprobaciones,
      Instantaneas instantaneas,
      Escrituras escrituras,
      Auditoria auditoria,
      Clock reloj) {
    this.acceso = acceso;
    this.interesados = interesados;
    this.documentos = documentos;
    this.comprobaciones = comprobaciones;
    this.instantaneas = instantaneas;
    this.escrituras = escrituras;
    this.auditoria = auditoria;
    this.reloj = reloj;
  }

  /** Guarda el formulario de la fase actual, aunque esté incompleto. */
  @Transactional
  public ResultadoOperacion guardarFormulario(
      UUID expedienteId,
      String fase,
      int versionEsperada,
      Map<String, Object> datos,
      Actor actor,
      String clave) {
    return escrituras.unaSolaVez(
        actor,
        clave,
        "GUARDAR_FORMULARIO",
        Arrays.asList(expedienteId, fase, versionEsperada, datos),
        () -> {
          var expediente = acceso.tomar(expedienteId, versionEsperada, actor);
          var actual = acceso.faseActual(expediente);
          if (!actual.getCodigo().equals(fase)) {
            throw new ErrorDominio(
                CodigoError.FASE_NO_EDITABLE,
                "Solo se puede editar la fase actual, " + actual.getCodigo());
          }
          if (actual.getFormularioSchema() == null) {
            throw new ErrorDominio(
                CodigoError.FASE_NO_EDITABLE,
                "La fase " + actual.getCodigo() + " no tiene formulario");
          }
          var limpios = Formularios.sinVacios(datos);
          var inicial = acceso.faseInicial(expediente);
          var solicitud =
              actual.getId().equals(inicial.getId())
                  ? limpios
                  : acceso.datosDe(expediente, inicial).getDatos();
          comprobaciones.valores(
              actual,
              limpios,
              solicitud,
              RESOLUCION.equals(actual.getCodigo()) ? limpios : Map.of());

          var fila = acceso.datosDe(expediente, actual);
          var antes = new LinkedHashMap<>(fila.getDatos());
          fila.guardar(limpios);
          auditoria.registrarCambios(
              expedienteId, actor, AccionAuditoria.FORMULARIO_GUARDADO, antes, limpios);
          return AccesoExpedientes.resultado(expediente, actual, null);
        });
  }

  /** Corrige los datos del interesado, mientras el expediente está en la fase inicial. */
  @Transactional
  public ResultadoOperacion corregirInteresado(
      UUID expedienteId, int versionEsperada, DatosInteresado datos, Actor actor, String clave) {
    return escrituras.unaSolaVez(
        actor,
        clave,
        "CORREGIR_INTERESADO",
        Arrays.asList(expedienteId, versionEsperada, datos),
        () -> {
          var expediente = acceso.tomar(expedienteId, versionEsperada, actor);
          var actual = acceso.faseActual(expediente);
          if (!actual.getId().equals(acceso.faseInicial(expediente).getId())) {
            throw new ErrorDominio(
                CodigoError.FASE_NO_EDITABLE,
                "El interesado solo se puede corregir en la fase inicial");
          }
          comprobaciones.interesado(datos);
          var interesado = interesados.findByExpedienteId(expedienteId).orElseThrow();
          var antes = instantaneas.de(interesado.datos());
          interesado.cambiar(datos);
          auditoria.registrarCambios(
              expedienteId,
              actor,
              AccionAuditoria.INTERESADO_CORREGIDO,
              antes,
              instantaneas.de(interesado.datos()));
          return AccesoExpedientes.resultado(expediente, actual, null);
        });
  }

  /** Registra en la fase actual un documento ya almacenado. */
  @Transactional
  public ResultadoOperacion registrarDocumento(
      UUID expedienteId, int versionEsperada, NuevoDocumento documento, Actor actor, String clave) {
    return escrituras.unaSolaVez(
        actor,
        clave,
        "REGISTRAR_DOCUMENTO",
        Arrays.asList(expedienteId, versionEsperada, documento),
        () -> {
          var expediente = acceso.tomar(expedienteId, versionEsperada, actor);
          var actual = acceso.faseActual(expediente);
          var tipo = comprobaciones.documento(actual, documento);
          var guardado =
              documentos.save(
                  new Documento(
                      acceso.datosDe(expediente, actual).getId(),
                      tipo.getId(),
                      documento,
                      actor.usuario(),
                      reloj.instant()));
          auditoria.registrar(
              expedienteId,
              actor,
              AccionAuditoria.DOCUMENTO_REGISTRADO,
              null,
              instantaneas.de(documento));
          return AccesoExpedientes.resultado(expediente, actual, guardado.getId());
        });
  }
}
