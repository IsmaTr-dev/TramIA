package dev.tramia.expediente;

import dev.tramia.comun.Fallo;
import dev.tramia.procedimiento.Fase;
import dev.tramia.procedimiento.TipoDocumento;
import dev.tramia.procedimiento.TipoDocumentoRepository;
import dev.tramia.procedimiento.Transicion;
import dev.tramia.validacion.ValidadorFormulario;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Lo que una transición pide y aún no está. Es la única implementación: la usan el alta, la
 * consulta de requisitos y el avance, para que no se contradigan.
 */
@Component
class Requisitos {

  private final ValidadorFormulario validador;
  private final TipoDocumentoRepository tipos;

  Requisitos(ValidadorFormulario validador, TipoDocumentoRepository tipos) {
    this.validador = validador;
    this.tipos = tipos;
  }

  record Pendientes(List<Fallo> campos, List<String> documentos) {

    boolean ninguno() {
      return campos.isEmpty() && documentos.isEmpty();
    }
  }

  Pendientes de(
      Fase origen, Transicion transicion, Map<String, Object> datos, Set<UUID> tiposAportados) {
    var campos = new ArrayList<Fallo>();
    if (transicion.isExigeFormulario() && origen.getFormularioSchema() != null) {
      var formulario = validador.validar(origen.getFormularioSchema(), datos);
      campos.addAll(formulario.faltan());
      campos.addAll(formulario.erroneos());
    }
    var sinAportar =
        transicion.getDocumentosRequeridos().stream()
            .filter(tipo -> !tiposAportados.contains(tipo))
            .toList();
    var documentos =
        tipos.findByIdIn(sinAportar).stream().map(TipoDocumento::getCodigo).sorted().toList();
    return new Pendientes(campos, documentos);
  }
}
