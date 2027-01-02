package dev.tramia.seguridad;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/** Reconoce al llamante por la clave de la cabecera {@code Authorization: Bearer}. */
class FiltroClave extends OncePerRequestFilter {

  static final String ESCRIBIR = "ESCRIBIR";

  private static final String PREFIJO = "Bearer ";

  private final Claves claves;

  FiltroClave(Claves claves) {
    this.claves = claves;
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest peticion, HttpServletResponse respuesta, FilterChain cadena)
      throws ServletException, IOException {
    var cabecera = peticion.getHeader(HttpHeaders.AUTHORIZATION);
    if (cabecera != null && cabecera.startsWith(PREFIJO)) {
      claves.llamante(cabecera.substring(PREFIJO.length())).ifPresent(FiltroClave::identificar);
    }
    cadena.doFilter(peticion, respuesta);
  }

  private static void identificar(Llamante llamante) {
    var permisos =
        llamante.escribe()
            ? List.of(new SimpleGrantedAuthority(ESCRIBIR))
            : List.<SimpleGrantedAuthority>of();
    var contexto = SecurityContextHolder.createEmptyContext();
    contexto.setAuthentication(
        UsernamePasswordAuthenticationToken.authenticated(llamante, null, permisos));
    SecurityContextHolder.setContext(contexto);
  }
}
