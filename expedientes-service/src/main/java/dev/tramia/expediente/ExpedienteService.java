package dev.tramia.expediente;

import dev.tramia.auditoria.AccionAuditoria;
import dev.tramia.auditoria.Auditoria;
import dev.tramia.comun.Actor;
import dev.tramia.comun.CodigoError;
import dev.tramia.comun.ErrorDominio;
import dev.tramia.comun.Fallo;
import dev.tramia.idempotencia.Idempotencia;
import dev.tramia.procedimiento.Fase;
import dev.tramia.procedimiento.FaseRepository;
import dev.tramia.procedimiento.ProcedimientoVersionRepository;
import dev.tramia.procedimiento.Provincia;
import dev.tramia.procedimiento.ProvinciaRepository;
import dev.tramia.procedimiento.TipoDocumento;
import dev.tramia.procedimiento.TipoDocumentoRepository;
import dev.tramia.procedimiento.TransicionRepository;
import dev.tramia.validacion.ReglasImportes;
import dev.tramia.validacion.ValidadorFormulario;
import dev.tramia.validacion.ValidadorInteresado;
import java.time.Clock;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/** Las operaciones sobre expedientes. Ni la interfaz ni el asistente pueden saltarse sus reglas. */
@Service
public class ExpedienteService {

  private static final Pattern SHA_256 = Pattern.compile("[0-9a-f]{64}");

  private final ExpedienteRepository expedientes;
  private final InteresadoRepository interesados;
  private final ExpedienteFaseRepository fasesDeExpediente;
  private final DocumentoRepository documentos;
  private final ProcedimientoVersionRepository versiones;
  private final FaseRepository fases;
  private final TransicionRepository transiciones;
  private final TipoDocumentoRepository tipos;
  private final ProvinciaRepository provincias;
  private final ValidadorFormulario validador;
  private final Requisitos requisitos;
  private final Numeracion numeracion;
  private final Auditoria auditoria;
  private final Idempotencia idempotencia;
  private final JsonMapper json;
  private final Clock reloj;

  ExpedienteService(
      ExpedienteRepository expedientes,
      InteresadoRepository interesados,
      ExpedienteFaseRepository fasesDeExpediente,
      DocumentoRepository documentos,
      ProcedimientoVersionRepository versiones,
      FaseRepository fases,
      TransicionRepository transiciones,
      TipoDocumentoRepository tipos,
      ProvinciaRepository provincias,
      ValidadorFormulario validador,
      Requisitos requisitos,
      Numeracion numeracion,
      Auditoria auditoria,
      Idempotencia idempotencia,
      JsonMapper json,
      Clock reloj) {
    this.expedientes = expedientes;
    this.interesados = interesados;
    this.fasesDeExpediente = fasesDeExpediente;
    this.documentos = documentos;
    this.versiones = versiones;
    this.fases = fases;
    this.transiciones = transiciones;
    this.tipos = tipos;
    this.provincias = provincias;
    this.validador = validador;
    this.requisitos = requisitos;
    this.numeracion = numeracion;
    this.auditoria = auditoria;
    this.idempotencia = idempotencia;
    this.json = json;
    this.reloj = reloj;
  }

  /** Crea el expediente en la fase inicial. Exige lo mismo que la transición que sale de ella. */
  @Transactional
  public ResultadoOperacion crear(AltaExpediente alta, Actor actor, String clave) {
    return idempotencia.ejecutar(
        actor,
        clave,
        "ALTA",
        alta,
        ResultadoOperacion.class,
        ResultadoOperacion::expedienteId,
        () -> darDeAlta(alta, actor));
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

    validar(alta.interesado());
    var datos = Formularios.sinVacios(alta.datos());
    validarValores(inicial, datos, datos, Map.of());

    var nuevos = alta.documentos() == null ? List.<NuevoDocumento>of() : alta.documentos();
    var tiposAportados = nuevos.stream().map(nuevo -> tipoPermitido(inicial, nuevo)).toList();
    var aportados = tiposAportados.stream().map(TipoDocumento::getId).collect(Collectors.toSet());
    for (var transicion : transiciones.findByFaseOrigenId(inicial.getId())) {
      exigirNada(requisitos.de(inicial, transicion, datos, aportados));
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
      registrados.add(ficha(nuevo));
    }

    var creado = new LinkedHashMap<String, Object>();
    creado.put("numero", numero);
    creado.put("fase", inicial.getCodigo());
    creado.put("interesado", comoMapa(interesado.datos()));
    creado.put("datos", datos);
    creado.put("documentos", registrados);
    auditoria.registrar(expediente.getId(), actor, AccionAuditoria.ALTA, null, creado);

    return new ResultadoOperacion(
        expediente.getId(), numero, inicial.getCodigo(), expediente.getVersion(), null);
  }

  private void validar(DatosInteresado datos) {
    var provincia =
        datos.provinciaId() == null
            ? null
            : provincias.findById(datos.provinciaId()).map(Provincia::getCodigo).orElse(null);
    var fallos = ValidadorInteresado.validar(datos, provincia);
    if (!fallos.isEmpty()) {
      throw new ErrorDominio(
          CodigoError.DATOS_NO_VALIDOS, "Los datos del interesado no son válidos", fallos);
    }
  }

  /** Rechaza valores mal formados; lo que falte no importa aquí. */
  private void validarValores(
      Fase fase,
      Map<String, Object> datos,
      Map<String, Object> solicitud,
      Map<String, Object> resolucion) {
    var fallos = new ArrayList<Fallo>();
    if (fase.getFormularioSchema() != null) {
      fallos.addAll(validador.validar(fase.getFormularioSchema(), datos).erroneos());
    } else {
      datos.keySet().forEach(campo -> fallos.add(new Fallo(campo, "la fase no tiene formulario")));
    }
    fallos.addAll(ReglasImportes.comprobar(solicitud, resolucion));
    if (!fallos.isEmpty()) {
      throw new ErrorDominio(
          CodigoError.FORMULARIO_NO_VALIDO, "El formulario tiene valores no válidos", fallos);
    }
  }

  private TipoDocumento tipoPermitido(Fase fase, NuevoDocumento nuevo) {
    var tipo =
        tipos
            .findByCodigo(nuevo.tipo())
            .filter(t -> fase.getDocumentosPermitidos().contains(t.getId()))
            .orElseThrow(() ->
                new ErrorDominio(
                    CodigoError.DOCUMENTO_NO_PERMITIDO,
                    "En la fase " + fase.getCodigo() + " no se admite " + nuevo.tipo(),
                    List.of(),
                    List.of(String.valueOf(nuevo.tipo()))));
    validar(nuevo);
    return tipo;
  }

  private static void validar(NuevoDocumento nuevo) {
    var fallos = new ArrayList<Fallo>();
    if (esVacio(nuevo.nombreOriginal())) {
      fallos.add(new Fallo("nombreOriginal", "es obligatorio"));
    }
    if (esVacio(nuevo.tipoMime())) {
      fallos.add(new Fallo("tipoMime", "es obligatorio"));
    }
    if (nuevo.tamanoBytes() <= 0) {
      fallos.add(new Fallo("tamanoBytes", "el fichero está vacío"));
    }
    if (nuevo.sha256() == null || !SHA_256.matcher(nuevo.sha256()).matches()) {
      fallos.add(new Fallo("sha256", "no es un resumen SHA-256"));
    }
    if (esVacio(nuevo.rutaAlmacenamiento())) {
      fallos.add(new Fallo("rutaAlmacenamiento", "es obligatoria"));
    }
    if (!fallos.isEmpty()) {
      throw new ErrorDominio(
          CodigoError.DATOS_NO_VALIDOS, "Los datos del documento no son válidos", fallos);
    }
  }

  private static boolean esVacio(String valor) {
    return valor == null || valor.isBlank();
  }

  private static void exigirNada(Requisitos.Pendientes pendientes) {
    if (!pendientes.ninguno()) {
      throw new ErrorDominio(
          CodigoError.REQUISITOS_PENDIENTES,
          "Faltan requisitos",
          pendientes.campos(),
          pendientes.documentos());
    }
  }

  private Map<String, Object> comoMapa(Object valor) {
    return json.convertValue(valor, new TypeReference<LinkedHashMap<String, Object>>() {});
  }

  private static Map<String, Object> ficha(NuevoDocumento nuevo) {
    return Map.of("tipo", nuevo.tipo(), "nombre", nuevo.nombreOriginal(), "sha256", nuevo.sha256());
  }
}
