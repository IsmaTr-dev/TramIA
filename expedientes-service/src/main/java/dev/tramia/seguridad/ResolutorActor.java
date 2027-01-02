package dev.tramia.seguridad;

import dev.tramia.comun.Actor;
import dev.tramia.comun.CodigoError;
import dev.tramia.comun.ErrorDominio;
import dev.tramia.comun.Origen;
import java.util.List;
import java.util.UUID;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.MethodParameter;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Da a los controladores el {@link Actor} de una escritura. El origen sale de la clave con la que
 * se llama, nunca de un dato que elija quien llama.
 */
@Configuration
class ResolutorActor implements WebMvcConfigurer, HandlerMethodArgumentResolver {

  static final String CABECERA = "Idempotency-Key";

  /** No hay usuarios: es siempre la misma persona, a mano o aprobando al asistente. */
  private static final String USUARIO = "tramitador";

  @Override
  public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolutores) {
    resolutores.add(this);
  }

  @Override
  public boolean supportsParameter(MethodParameter parametro) {
    return parametro.getParameterType() == Actor.class;
  }

  @Override
  public Actor resolveArgument(
      MethodParameter parametro,
      ModelAndViewContainer contenedor,
      NativeWebRequest peticion,
      WebDataBinderFactory binder) {
    var clave = peticion.getHeader(CABECERA);
    if (clave == null || clave.isBlank()) {
      throw new ErrorDominio(CodigoError.PETICION_NO_VALIDA, "Falta la cabecera " + CABECERA);
    }
    var llamante = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    return llamante == Llamante.IA
        ? new Actor(USUARIO, Origen.ASISTENTE, aprobacion(clave))
        : Actor.manual(USUARIO);
  }

  private static UUID aprobacion(String clave) {
    try {
      var id = UUID.fromString(clave);
      // Una sola forma de escribirlo: otra grafía sería otra clave y se escribiría dos veces
      if (id.toString().equals(clave)) {
        return id;
      }
    } catch (IllegalArgumentException e) {
      // Se trata igual que una grafía no válida
    }
    throw new ErrorDominio(
        CodigoError.PETICION_NO_VALIDA,
        "Con esta clave de acceso, " + CABECERA + " debe ser el id de la aprobación, un UUID");
  }
}
