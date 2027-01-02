package dev.tramia.expediente.controller;

import dev.tramia.almacen.AlmacenDocumentos;
import dev.tramia.comun.Actor;
import dev.tramia.comun.CodigoError;
import dev.tramia.comun.ErrorDominio;
import dev.tramia.expediente.dto.AltaExpediente;
import dev.tramia.expediente.dto.AltaPeticion;
import dev.tramia.expediente.dto.DocumentoPeticion;
import dev.tramia.expediente.dto.FormularioPeticion;
import dev.tramia.expediente.dto.InteresadoPeticion;
import dev.tramia.expediente.dto.NuevoDocumento;
import dev.tramia.expediente.dto.ResultadoOperacion;
import dev.tramia.expediente.dto.TransicionPeticion;
import dev.tramia.expediente.service.AltaExpedienteService;
import dev.tramia.expediente.service.EdicionExpedienteService;
import dev.tramia.expediente.service.TramitacionService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Todas las escrituras llevan {@code Idempotency-Key}. */
@RestController
@RequestMapping("/expedientes")
@Tag(name = "expedientes")
class EscriturasController {

  private final AltaExpedienteService altas;
  private final EdicionExpedienteService ediciones;
  private final TramitacionService tramitacion;
  private final AlmacenDocumentos almacen;

  EscriturasController(
      AltaExpedienteService altas,
      EdicionExpedienteService ediciones,
      TramitacionService tramitacion,
      AlmacenDocumentos almacen) {
    this.altas = altas;
    this.ediciones = ediciones;
    this.tramitacion = tramitacion;
    this.almacen = almacen;
  }

  @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  @ResponseStatus(HttpStatus.CREATED)
  ResponseEntity<ResultadoOperacion> crearExpediente(
      @RequestHeader("Idempotency-Key") String clave,
      Actor actor,
      @Valid @RequestPart("alta") AltaPeticion alta,
      @RequestPart(value = "ficheros", required = false) List<MultipartFile> ficheros) {
    var recibidos = ficheros == null ? List.<MultipartFile>of() : ficheros;
    if (recibidos.size() != alta.documentos().size()) {
      throw new ErrorDominio(
          CodigoError.PETICION_NO_VALIDA,
          "Hay "
              + alta.documentos().size()
              + " documentos y "
              + recibidos.size()
              + " ficheros: tiene que haber un tipo por fichero, en el mismo orden");
    }
    var documentos = new ArrayList<NuevoDocumento>();
    for (var i = 0; i < recibidos.size(); i++) {
      documentos.add(almacenar(alta.documentos().get(i).tipo(), recibidos.get(i)));
    }
    var creado =
        altas.crear(
            new AltaExpediente(alta.procedimiento(), alta.interesado(), alta.datos(), documentos),
            actor,
            clave);
    return ResponseEntity.created(URI.create("/expedientes/" + creado.expedienteId())).body(creado);
  }

  @PutMapping("/{id}/fases/{fase}/formulario")
  ResultadoOperacion guardarFormulario(
      @RequestHeader("Idempotency-Key") String clave,
      Actor actor,
      @PathVariable UUID id,
      @PathVariable String fase,
      @Valid @RequestBody FormularioPeticion peticion) {
    return ediciones.guardarFormulario(
        id, fase, peticion.version(), peticion.datos(), actor, clave);
  }

  @PutMapping("/{id}/interesado")
  ResultadoOperacion corregirInteresado(
      @RequestHeader("Idempotency-Key") String clave,
      Actor actor,
      @PathVariable UUID id,
      @Valid @RequestBody InteresadoPeticion peticion) {
    return ediciones.corregirInteresado(
        id, peticion.version(), peticion.interesado(), actor, clave);
  }

  @PostMapping(path = "/{id}/documentos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  @ResponseStatus(HttpStatus.CREATED)
  ResultadoOperacion subirDocumento(
      @RequestHeader("Idempotency-Key") String clave,
      Actor actor,
      @PathVariable UUID id,
      @Valid @ModelAttribute DocumentoPeticion documento) {
    return ediciones.registrarDocumento(
        id, documento.version(), almacenar(documento.tipo(), documento.fichero()), actor, clave);
  }

  @PostMapping("/{id}/transiciones")
  ResultadoOperacion avanzarFase(
      @RequestHeader("Idempotency-Key") String clave,
      Actor actor,
      @PathVariable UUID id,
      @Valid @RequestBody TransicionPeticion peticion) {
    return tramitacion.avanzar(id, peticion.faseDestino(), peticion.version(), actor, clave);
  }

  private NuevoDocumento almacenar(String tipo, MultipartFile fichero) {
    try (var contenido = fichero.getInputStream()) {
      var guardado = almacen.guardar(contenido);
      return new NuevoDocumento(
          tipo,
          nombre(fichero.getOriginalFilename()),
          MediaType.APPLICATION_PDF_VALUE,
          guardado.tamanoBytes(),
          guardado.sha256(),
          guardado.ruta());
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  /** Solo el nombre, sin carpetas: se guarda para mostrarlo, nunca se usa como ruta. */
  private static String nombre(String original) {
    var nombre = original == null ? "" : original.replace('\\', '/');
    nombre = nombre.substring(nombre.lastIndexOf('/') + 1).strip();
    if (nombre.isEmpty()) {
      return "documento.pdf";
    }
    return nombre.length() > 255 ? nombre.substring(nombre.length() - 255) : nombre;
  }
}
