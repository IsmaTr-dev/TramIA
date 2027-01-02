package dev.tramia.expediente.controller;

import dev.tramia.almacen.AlmacenDocumentos;
import dev.tramia.auditoria.ConsultaAuditoria;
import dev.tramia.auditoria.EventoConsulta;
import dev.tramia.comun.CodigoError;
import dev.tramia.comun.ErrorDominio;
import dev.tramia.comun.Fallo;
import dev.tramia.expediente.dto.DetalleExpediente;
import dev.tramia.expediente.dto.FiltroExpedientes;
import dev.tramia.expediente.dto.PaginaExpedientes;
import dev.tramia.expediente.dto.RequisitosTransicion;
import dev.tramia.expediente.service.ConsultaExpedientesService;
import dev.tramia.expediente.service.TramitacionService;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/expedientes")
@Tag(name = "expedientes")
class ConsultasController {

  private static final int MAXIMO_POR_PAGINA = 100;

  private final ConsultaExpedientesService consultas;
  private final TramitacionService tramitacion;
  private final ConsultaAuditoria auditoria;
  private final AlmacenDocumentos almacen;

  ConsultasController(
      ConsultaExpedientesService consultas,
      TramitacionService tramitacion,
      ConsultaAuditoria auditoria,
      AlmacenDocumentos almacen) {
    this.consultas = consultas;
    this.tramitacion = tramitacion;
    this.auditoria = auditoria;
    this.almacen = almacen;
  }

  @GetMapping
  PaginaExpedientes buscarExpedientes(
      @RequestParam(required = false) String numero,
      @RequestParam(required = false) String nif,
      @RequestParam(required = false) String nombre,
      @RequestParam(required = false) String fase,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size) {
    if (page < 0) {
      throw pagina("page", "no puede ser negativo");
    }
    if (size < 1 || size > MAXIMO_POR_PAGINA) {
      throw pagina("size", "debe estar entre 1 y " + MAXIMO_POR_PAGINA);
    }
    return consultas.buscar(new FiltroExpedientes(numero, nif, nombre, fase), page, size);
  }

  @GetMapping("/{id}")
  DetalleExpediente obtenerExpediente(@PathVariable UUID id) {
    return consultas.detalle(id);
  }

  @GetMapping("/{id}/requisitos-pendientes")
  List<RequisitosTransicion> consultarRequisitosPendientes(@PathVariable UUID id) {
    return tramitacion.requisitosPendientes(id);
  }

  @GetMapping("/{id}/auditoria")
  List<EventoConsulta> consultarAuditoria(@PathVariable UUID id) {
    consultas.comprobarQueExiste(id);
    return auditoria.de(id);
  }

  @GetMapping(
      path = "/{id}/documentos/{documentoId}/contenido",
      produces = MediaType.APPLICATION_PDF_VALUE)
  @ApiResponse(
      responseCode = "200",
      content =
          @Content(
              mediaType = MediaType.APPLICATION_PDF_VALUE,
              schema = @Schema(type = "string", format = "binary")))
  ResponseEntity<Resource> descargarDocumento(
      @PathVariable UUID id, @PathVariable UUID documentoId) {
    var fichero = consultas.fichero(id, documentoId);
    var adjunto =
        ContentDisposition.attachment().filename(fichero.nombre(), StandardCharsets.UTF_8).build();
    return ResponseEntity.ok()
        .header(HttpHeaders.CONTENT_DISPOSITION, adjunto.toString())
        .contentType(MediaType.parseMediaType(fichero.tipoMime()))
        .contentLength(fichero.tamanoBytes())
        .body(new InputStreamResource(almacen.leer(fichero.rutaAlmacenamiento())));
  }

  private static ErrorDominio pagina(String campo, String motivo) {
    return new ErrorDominio(
        CodigoError.PETICION_NO_VALIDA,
        "La página pedida no es válida",
        List.of(new Fallo(campo, motivo)));
  }
}
