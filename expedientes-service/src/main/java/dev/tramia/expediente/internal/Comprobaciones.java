package dev.tramia.expediente.internal;

import dev.tramia.comun.CodigoError;
import dev.tramia.comun.ErrorDominio;
import dev.tramia.comun.Fallo;
import dev.tramia.expediente.dto.DatosInteresado;
import dev.tramia.expediente.dto.NuevoDocumento;
import dev.tramia.procedimiento.model.Fase;
import dev.tramia.procedimiento.model.Provincia;
import dev.tramia.procedimiento.model.TipoDocumento;
import dev.tramia.procedimiento.repository.ProvinciaRepository;
import dev.tramia.procedimiento.repository.TipoDocumentoRepository;
import dev.tramia.validacion.ReglasImportes;
import dev.tramia.validacion.ValidadorFormulario;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * Lo que se comprueba antes de escribir. Cada método lanza el error del dominio que corresponda.
 */
@Component
public class Comprobaciones {

  private static final Pattern SHA_256 = Pattern.compile("[0-9a-f]{64}");

  private final ProvinciaRepository provincias;
  private final TipoDocumentoRepository tipos;
  private final ValidadorFormulario validador;

  Comprobaciones(
      ProvinciaRepository provincias,
      TipoDocumentoRepository tipos,
      ValidadorFormulario validador) {
    this.provincias = provincias;
    this.tipos = tipos;
    this.validador = validador;
  }

  public void interesado(DatosInteresado datos) {
    var provincia =
        datos.provinciaId() == null
            ? null
            : provincias.findById(datos.provinciaId()).map(Provincia::getCodigo).orElse(null);
    var fallos =
        ValidadorInteresado.validar(datos, provincia).stream()
            .map(fallo -> fallo.en("interesado"))
            .toList();
    if (!fallos.isEmpty()) {
      throw new ErrorDominio(
          CodigoError.DATOS_NO_VALIDOS, "Los datos del interesado no son válidos", fallos);
    }
  }

  /** Rechaza valores mal formados; lo que falte no importa aquí. */
  public void valores(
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
          CodigoError.FORMULARIO_NO_VALIDO,
          "El formulario tiene valores no válidos",
          fallos.stream().map(fallo -> fallo.en("datos")).toList());
    }
  }

  /**
   * @return el tipo del documento, si la fase lo admite y la ficha está completa
   */
  public TipoDocumento documento(Fase fase, NuevoDocumento nuevo) {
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
    ficha(nuevo);
    return tipo;
  }

  public static void nadaPendiente(Requisitos.Pendientes pendientes) {
    if (!pendientes.ninguno()) {
      throw new ErrorDominio(
          CodigoError.REQUISITOS_PENDIENTES,
          "Faltan requisitos",
          pendientes.campos(),
          pendientes.documentos());
    }
  }

  private static void ficha(NuevoDocumento nuevo) {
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
}
