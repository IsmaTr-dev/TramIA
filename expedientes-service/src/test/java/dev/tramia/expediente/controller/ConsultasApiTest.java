package dev.tramia.expediente.controller;

import static dev.tramia.Peticiones.alta;
import static dev.tramia.Peticiones.clave;
import static dev.tramia.Peticiones.multipartAlta;
import static dev.tramia.Peticiones.pdf;
import static org.assertj.core.api.Assertions.assertThat;

import dev.tramia.ApiTest;
import dev.tramia.Ejemplos;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.JsonNode;

class ConsultasApiTest extends ApiTest {

  @Autowired JdbcTemplate jdbc;

  @Test
  void elDetalleTraeTodoSinLaRutaDeAlmacenamiento() {
    var creado = crear("Detalle", "Prueba", "12345678Z", pdf("detalle " + UUID.randomUUID()));

    var respuesta = consultar("/expedientes/" + creado);
    var detalle = respuesta.json();

    assertThat(respuesta.estado()).isEqualTo(200);
    assertThat(detalle.path("numero").asString()).startsWith("SUB-");
    assertThat(detalle.path("faseActual").asString()).isEqualTo("SOLICITUD");
    assertThat(detalle.path("version").asInt()).isZero();
    assertThat(detalle.path("procedimientoVersionId").asString()).isNotBlank();
    assertThat(detalle.path("interesado").path("nombre").asString()).isEqualTo("Detalle");
    assertThat(detalle.path("fases").get(0).path("datos").path("titulo").asString())
        .isEqualTo("Huerto urbano");
    var documento = detalle.path("documentos").get(0);
    assertThat(documento.path("tipo").asString()).isEqualTo("SOLICITUD_FIRMADA");
    assertThat(documento.path("fase").asString()).isEqualTo("SOLICITUD");
    assertThat(new String(respuesta.cuerpo())).doesNotContain("ruta");
  }

  @Test
  void seDescargaElDocumentoSubido() {
    var contenido = pdf("descarga " + UUID.randomUUID());
    var creado = crear("Descarga", "Prueba", "12345678Z", contenido);
    var documento =
        consultar("/expedientes/" + creado).json().path("documentos").get(0).path("id").asString();

    var respuesta = consultar("/expedientes/" + creado + "/documentos/" + documento + "/contenido");

    assertThat(respuesta.estado()).isEqualTo(200);
    assertThat(respuesta.cuerpo()).isEqualTo(contenido);
    assertThat(respuesta.cabeceras().getContentType().toString()).isEqualTo("application/pdf");
    assertThat(respuesta.cabeceras().getFirst(HttpHeaders.CONTENT_DISPOSITION))
        .startsWith("attachment;")
        .contains("fichero0.pdf");
    assertThat(respuesta.cabeceras().getFirst("X-Content-Type-Options")).isEqualTo("nosniff");
  }

  @Test
  void unDocumentoNoSeDescargaDesdeOtroExpediente() {
    var uno = crear("Uno", "Prueba", "12345678Z", pdf("uno " + UUID.randomUUID()));
    var otro = crear("Otro", "Prueba", "12345678Z", pdf("otro " + UUID.randomUUID()));
    var documento =
        consultar("/expedientes/" + uno).json().path("documentos").get(0).path("id").asString();

    var respuesta = consultar("/expedientes/" + otro + "/documentos/" + documento + "/contenido");

    assertThat(respuesta.estado()).isEqualTo(404);
    assertThat(respuesta.codigo()).isEqualTo("NO_ENCONTRADO");
  }

  @Test
  void laAuditoriaSaleEnOrden() {
    var creado = crear("Auditoria", "Prueba", "12345678Z", pdf("aud " + UUID.randomUUID()));
    pedir(
        HttpMethod.PUT,
        "/expedientes/" + creado + "/fases/SOLICITUD/formulario",
        CLAVE_FRONTEND,
        Map.of("version", 0, "datos", Map.of("titulo", "Cambiado")),
        Map.of("Idempotency-Key", clave()));

    var eventos = consultar("/expedientes/" + creado + "/auditoria").json();

    assertThat(eventos.get(0).path("accion").asString()).isEqualTo("ALTA");
    assertThat(eventos.get(1).path("accion").asString()).isEqualTo("FORMULARIO_GUARDADO");
    assertThat(eventos.get(1).path("origen").asString()).isEqualTo("MANUAL");
    assertThat(eventos.get(1).path("despues").path("titulo").asString()).isEqualTo("Cambiado");
  }

  @Test
  void loQueNoExisteEsUn404() {
    var inventado = UUID.randomUUID();

    for (var ruta :
        List.of(
            "/expedientes/" + inventado,
            "/expedientes/" + inventado + "/auditoria",
            "/expedientes/" + inventado + "/requisitos-pendientes")) {
      var respuesta = consultar(ruta);

      assertThat(respuesta.estado()).as(ruta).isEqualTo(404);
      assertThat(respuesta.codigo()).isEqualTo("NO_ENCONTRADO");
    }
  }

  @Test
  void seBuscaPorNombreSinMirarTildesNiMayusculas() {
    var creado = crear("Íñigo", "Múñoz Zzbusca", "12345678Z", pdf("tildes " + UUID.randomUUID()));

    for (var nombre : List.of("iñigo", "INIGO MUNOZ", "muñoz zzbusca", "ñoz zzb")) {
      assertThat(ids(buscar("nombre=" + nombre))).as(nombre).containsExactly(creado);
    }
    assertThat(ids(buscar("nombre=zzbusca%"))).isEmpty();
  }

  @Test
  void cadaPalabraDelNombreSeBuscaPorSeparado() {
    var creado =
        crear("Zoë Begoña", "Zzpalabras Peña", "12345678Z", pdf("palabras " + UUID.randomUUID()));
    // Así llega una tilde pegada desde algunos programas: la letra y, aparte, el acento
    var descompuesto = Normalizer.normalize("Begoña Zzpalabras", Normalizer.Form.NFD);

    for (var nombre :
        List.of("zzpalabras begona", "Zzpalabras Peña, Zoë", "  peña   zzpal ", descompuesto)) {
      assertThat(ids(buscar("nombre=" + nombre))).as(nombre).containsExactly(creado);
    }
    assertThat(ids(buscar("nombre=zzpalabras nadie"))).isEmpty();
  }

  @Test
  void losFiltrosSeCombinan() {
    var primero = crear("Filtro", "Zzfiltro Uno", "12345678Z", pdf("f1 " + UUID.randomUUID()));
    var segundo = crear("Filtro", "Zzfiltro Dos", "00000000T", pdf("f2 " + UUID.randomUUID()));
    var numero = consultar("/expedientes/" + primero).json().path("numero").asString();

    assertThat(ids(buscar("numero=" + numero))).containsExactly(primero);
    assertThat(ids(buscar("nombre=zzfiltro&nif=00000000t"))).containsExactly(segundo);
    assertThat(ids(buscar("nombre=zzfiltro&fase=SOLICITUD"))).containsExactly(segundo, primero);
    assertThat(ids(buscar("nombre=zzfiltro&fase=CIERRE"))).isEmpty();
  }

  @Test
  void elNumeroSeBuscaTambienAMedias() {
    var creado = crear("Trozo", "Zznumero", "12345678Z", pdf("n1 " + UUID.randomUUID()));
    var numero = consultar("/expedientes/" + creado).json().path("numero").asString();
    var delAnio = numero.substring(0, numero.lastIndexOf('-') + 1);
    var secuencia = numero.substring(numero.lastIndexOf('-') + 1);

    for (var trozo : List.of(numero, delAnio, delAnio.toLowerCase(), secuencia, " " + secuencia)) {
      assertThat(ids(buscar("nombre=zznumero&numero=" + trozo))).as(trozo).containsExactly(creado);
    }
    // Sin comodines: lo que se escribe se busca tal cual
    for (var trozo : List.of("SUB-1999", "%", "SUB_")) {
      assertThat(ids(buscar("nombre=zznumero&numero=" + trozo))).as(trozo).isEmpty();
    }
  }

  @Test
  void laBusquedaVaPorPaginas() {
    var primero = crear("Pagina", "Zzpagina", "12345678Z", pdf("p1 " + UUID.randomUUID()));
    var segundo = crear("Pagina", "Zzpagina", "12345678Z", pdf("p2 " + UUID.randomUUID()));

    var pagina = buscar("nombre=zzpagina&size=1&page=1");

    assertThat(pagina.path("page").asInt()).isEqualTo(1);
    assertThat(pagina.path("size").asInt()).isEqualTo(1);
    assertThat(pagina.path("total").asInt()).isEqualTo(2);
    assertThat(ids(pagina)).containsExactly(primero).doesNotContain(segundo);
    var resumen = pagina.path("contenido").get(0);
    assertThat(resumen.path("nif").asString()).isEqualTo("12345678Z");
    assertThat(resumen.path("apellidos").asString()).isEqualTo("Zzpagina");
    assertThat(resumen.path("fase").asString()).isEqualTo("SOLICITUD");
    assertThat(resumen.path("creadoEn").asString()).isNotBlank();
    assertThat(buscar("").path("size").asInt()).isEqualTo(20);
  }

  @Test
  void rechazaUnaPaginaImposible() {
    for (var consulta : List.of("page=-1", "size=0", "size=101", "page=uno")) {
      var respuesta = consultar("/expedientes?" + consulta);

      assertThat(respuesta.estado()).as(consulta).isEqualTo(400);
      assertThat(respuesta.codigo()).isEqualTo("PETICION_NO_VALIDA");
    }
  }

  private JsonNode buscar(String consulta) {
    var respuesta = consultar("/expedientes?" + consulta);
    assertThat(respuesta.estado()).as(new String(respuesta.cuerpo())).isEqualTo(200);
    return respuesta.json();
  }

  private static List<UUID> ids(JsonNode pagina) {
    var ids = new ArrayList<UUID>();
    pagina.path("contenido").forEach(e -> ids.add(UUID.fromString(e.path("id").asString())));
    return ids;
  }

  private UUID crear(String nombre, String apellidos, String nif, byte[] solicitud) {
    var sevilla = jdbc.queryForObject("select id from provincia where codigo = '41'", UUID.class);
    var cuerpo = alta(sevilla, "SOLICITUD_FIRMADA");
    var interesado = JSON.convertValue(Ejemplos.interesado(sevilla), Map.class);
    interesado.put("nombre", nombre);
    interesado.put("apellidos", apellidos);
    interesado.put("nif", nif);
    cuerpo.put("interesado", interesado);
    var respuesta =
        pedir(
            HttpMethod.POST,
            "/expedientes",
            CLAVE_FRONTEND,
            multipartAlta(cuerpo, solicitud),
            Map.of("Idempotency-Key", clave()));
    assertThat(respuesta.estado()).as(new String(respuesta.cuerpo())).isEqualTo(201);
    return UUID.fromString(respuesta.json().path("expedienteId").asString());
  }
}
