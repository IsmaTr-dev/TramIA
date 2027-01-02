package dev.tramia.seguridad;

import dev.tramia.comun.CodigoError;
import dev.tramia.comun.ErrorDominio;
import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

/** No hay usuarios: cada módulo llama con su clave, sin sesión ni cookies. */
@Configuration
@EnableConfigurationProperties(Claves.class)
class SeguridadConfig {

  @Bean
  SecurityFilterChain acceso(
      HttpSecurity http,
      Claves claves,
      @Qualifier("handlerExceptionResolver") HandlerExceptionResolver errores)
      throws Exception {
    return http
        // Sin cookies no hay nada que un CSRF pueda aprovechar
        .csrf(csrf -> csrf.disable())
        .logout(logout -> logout.disable())
        .requestCache(cache -> cache.disable())
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .addFilterBefore(new FiltroClave(claves), AuthorizationFilter.class)
        .authorizeHttpRequests(rutas ->
            rutas
                .dispatcherTypeMatchers(DispatcherType.ERROR)
                .permitAll()
                .requestMatchers(
                    "/actuator/health", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html")
                .permitAll()
                .requestMatchers(HttpMethod.GET, "/**")
                .authenticated()
                .requestMatchers(HttpMethod.HEAD, "/**")
                .authenticated()
                .anyRequest()
                .hasAuthority(FiltroClave.ESCRIBIR))
        // Los rechazos salen con el mismo formato que el resto de errores
        .exceptionHandling(fallos ->
            fallos
                .authenticationEntryPoint((peticion, respuesta, causa) ->
                    errores.resolveException(
                        peticion,
                        respuesta,
                        null,
                        new ErrorDominio(
                            CodigoError.NO_AUTENTICADO,
                            "Falta una clave de acceso válida en la cabecera Authorization")))
                .accessDeniedHandler((peticion, respuesta, causa) ->
                    errores.resolveException(
                        peticion,
                        respuesta,
                        null,
                        new ErrorDominio(CodigoError.SIN_PERMISO, "Esta clave solo permite leer"))))
        .build();
  }
}
