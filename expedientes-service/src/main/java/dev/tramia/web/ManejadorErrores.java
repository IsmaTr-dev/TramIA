package dev.tramia.web;

import dev.tramia.comun.CodigoError;
import dev.tramia.comun.ErrorDominio;
import dev.tramia.comun.Fallo;
import java.util.List;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import tools.jackson.databind.DatabindException;

/**
 * Todo error sale como {@code ProblemDetail} con {@code codigo}, {@code campos} y {@code
 * documentos}, también los que genera Spring antes de llegar al dominio. El texto lo leerá también
 * el asistente: dice qué falla y cómo corregirlo.
 */
@RestControllerAdvice
class ManejadorErrores extends ResponseEntityExceptionHandler {

  private static final Logger LOG = LoggerFactory.getLogger(ManejadorErrores.class);

  @ExceptionHandler(ErrorDominio.class)
  ResponseEntity<Object> dominio(ErrorDominio error, WebRequest peticion) {
    var estado = estado(error.codigo());
    var cabeceras = new HttpHeaders();
    if (estado == HttpStatus.UNAUTHORIZED) {
      cabeceras.set(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
    }
    var problema =
        problema(estado, detalle(error), error.codigo(), error.campos(), error.documentos());
    return createResponseEntity(problema, cabeceras, estado, peticion);
  }

  @ExceptionHandler(Exception.class)
  ResponseEntity<Object> inesperado(Exception error, WebRequest peticion) {
    LOG.error("Error no previsto", error);
    var estado = HttpStatus.INTERNAL_SERVER_ERROR;
    var problema =
        problema(
            estado, "Error interno del servicio", CodigoError.ERROR_INTERNO, List.of(), List.of());
    return createResponseEntity(problema, new HttpHeaders(), estado, peticion);
  }

  @Override
  protected ResponseEntity<Object> handleExceptionInternal(
      Exception error,
      Object cuerpo,
      HttpHeaders cabeceras,
      HttpStatusCode estado,
      WebRequest peticion) {
    var codigo =
        switch (estado.value()) {
          case 404 -> CodigoError.NO_ENCONTRADO;
          case 413 -> CodigoError.FICHERO_DEMASIADO_GRANDE;
          default ->
              estado.is5xxServerError()
                  ? CodigoError.ERROR_INTERNO
                  : CodigoError.PETICION_NO_VALIDA;
        };
    var problema = problema(estado, explicacion(error, estado), codigo, campos(error), List.of());
    return super.handleExceptionInternal(error, problema, cabeceras, estado, peticion);
  }

  private static ProblemDetail problema(
      HttpStatusCode estado,
      String detalle,
      CodigoError codigo,
      List<Fallo> campos,
      List<String> documentos) {
    var problema = ProblemDetail.forStatusAndDetail(estado, detalle);
    problema.setProperty("codigo", codigo);
    problema.setProperty("campos", campos);
    problema.setProperty("documentos", documentos);
    return problema;
  }

  private static String detalle(ErrorDominio error) {
    var detalle = new StringBuilder(error.getMessage());
    if (!error.campos().isEmpty()) {
      detalle
          .append(". Campos: ")
          .append(
              error.campos().stream()
                  .map(fallo -> fallo.campo() + " (" + fallo.motivo() + ")")
                  .collect(Collectors.joining(", ")));
    }
    if (error.codigo() == CodigoError.REQUISITOS_PENDIENTES && !error.documentos().isEmpty()) {
      detalle.append(". Documentos sin aportar: ").append(String.join(", ", error.documentos()));
    }
    return detalle.toString();
  }

  private static String explicacion(Exception error, HttpStatusCode estado) {
    return switch (error) {
      case MissingRequestHeaderException e -> "Falta la cabecera " + e.getHeaderName();
      case MissingServletRequestPartException e -> "Falta la parte " + e.getRequestPartName();
      case MissingServletRequestParameterException e ->
          "Falta el parámetro " + e.getParameterName();
      case MethodArgumentTypeMismatchException e ->
          "El valor de " + e.getName() + " no tiene el formato esperado";
      case MethodArgumentNotValidException e -> "Faltan datos obligatorios en la petición";
      case HttpMessageNotReadableException e ->
          "El cuerpo no es un JSON válido o un valor no tiene el tipo esperado";
      case MaxUploadSizeExceededException e ->
          "El fichero o la petición superan el tamaño admitido";
      default ->
          switch (estado.value()) {
            case 404 -> "No existe esa ruta";
            case 405 -> "La ruta no admite ese método";
            case 415 -> "La ruta no admite ese tipo de contenido";
            default -> "La petición no es válida";
          };
    };
  }

  private static List<Fallo> campos(Exception error) {
    if (error instanceof MethodArgumentNotValidException e) {
      return e.getBindingResult().getFieldErrors().stream()
          .map(campo -> new Fallo(campo.getField(), "es obligatorio"))
          .toList();
    }
    if (error.getCause() instanceof DatabindException e && !e.getPath().isEmpty()) {
      var ruta =
          e.getPath().stream()
              .map(paso -> paso.getPropertyName())
              .filter(nombre -> nombre != null)
              .collect(Collectors.joining("."));
      return List.of(new Fallo(ruta, "el valor no es válido"));
    }
    return List.of();
  }

  private static HttpStatus estado(CodigoError codigo) {
    return switch (codigo) {
      case PETICION_NO_VALIDA -> HttpStatus.BAD_REQUEST;
      case NO_AUTENTICADO -> HttpStatus.UNAUTHORIZED;
      case SIN_PERMISO -> HttpStatus.FORBIDDEN;
      case NO_ENCONTRADO -> HttpStatus.NOT_FOUND;
      case CONFLICTO_VERSION, TRANSICION_NO_PERMITIDA, FASE_NO_EDITABLE -> HttpStatus.CONFLICT;
      case FICHERO_DEMASIADO_GRANDE -> HttpStatus.CONTENT_TOO_LARGE;
      case FICHERO_NO_PERMITIDO -> HttpStatus.UNSUPPORTED_MEDIA_TYPE;
      case REQUISITOS_PENDIENTES,
          FORMULARIO_NO_VALIDO,
          DATOS_NO_VALIDOS,
          DOCUMENTO_NO_PERMITIDO,
          CLAVE_REUTILIZADA ->
          HttpStatus.UNPROCESSABLE_CONTENT;
      case ERROR_INTERNO -> HttpStatus.INTERNAL_SERVER_ERROR;
    };
  }
}
