package dev.tramia.expediente.controller;

import static dev.tramia.Peticiones.alta;
import static dev.tramia.Peticiones.clave;
import static dev.tramia.Peticiones.multipartAlta;
import static dev.tramia.Peticiones.multipartDocumento;
import static dev.tramia.Peticiones.pdf;
import static org.assertj.core.api.Assertions.assertThat;

import dev.tramia.ApiTest;
import dev.tramia.Ejemplos;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.JsonNode;

class EscriturasApiTest extends ApiTest {

  @Autowired JdbcTemplate jdbc;

  @Test
  void elAltaCreaElExpedienteConSuDocumento() {
    var respuesta = crear(clave(), pdf("solicitud " + UUID.randomUUID()));

    assertThat(respuesta.estado()).isEqualTo(201);
    var creado = respuesta.json();
    assertThat(creado.path("fase").asString()).isEqualTo("SOLICITUD");
    assertThat(creado.path("version").asInt()).isZero();
    assertThat(respuesta.cabeceras().getFirst(HttpHeaders.LOCATION))
        .isEqualTo("/expedientes/" + creado.path("expedienteId").asString());
    var documento =
        jdbc.queryForMap(
            """
            select d.nombre_original, d.tipo_mime, d.ruta_almacenamiento, d.sha256, d.subido_por
            from documento d join expediente_fase f on f.id = d.expediente_fase_id
            where f.expediente_id = ?
            """,
            id(creado));
    assertThat(documento)
        .containsEntry("nombre_original", "fichero0.pdf")
        .containsEntry("tipo_mime", "application/pdf")
        .containsEntry("subido_por", "tramitador");
    assertThat((String) documento.get("ruta_almacenamiento"))
        .endsWith((String) documento.get("sha256"))
        .doesNotContain("fichero0");
  }

  @Test
  void repetirElAltaConSusFicherosDevuelveLoMismo() {
    var clave = clave();
    var contenido = pdf("solicitud repetida " + UUID.randomUUID());
    var primero = crear(clave, contenido);
    var total = contar();

    var segundo = crear(clave, contenido);

    assertThat(segundo.estado()).isEqualTo(201);
    assertThat(segundo.json()).isEqualTo(primero.json());
    assertThat(contar()).isEqualTo(total);
  }

  @Test
  void laMismaClaveConOtroFicheroEsUnError() {
    var clave = clave();
    crear(clave, pdf("uno " + UUID.randomUUID()));

    var respuesta = crear(clave, pdf("otro " + UUID.randomUUID()));

    assertThat(respuesta.estado()).isEqualTo(422);
    assertThat(respuesta.codigo()).isEqualTo("CLAVE_REUTILIZADA");
  }

  @Test
  void losImportesConDecimalesLleganExactos() {
    var cuerpo = alta(sevilla(), "SOLICITUD_FIRMADA");
    var datos = Ejemplos.solicitud();
    datos.put("presupuestoTotal", new java.math.BigDecimal("12345678.91"));
    datos.put("importeSolicitado", new java.math.BigDecimal("1234567.89"));
    cuerpo.put("datos", datos);

    var creado =
        enviarAlta(CLAVE_FRONTEND, clave(), multipartAlta(cuerpo, pdf("decimales"))).json();

    var guardado =
        jdbc.queryForObject(
            "select datos ->> 'importeSolicitado' from expediente_fase where expediente_id = ?",
            String.class,
            id(creado));
    assertThat(guardado).isEqualTo("1234567.89");
  }

  @Test
  void sinSolicitudFirmadaSeDiceQueFalta() {
    var total = contar();

    var respuesta = enviarAlta(CLAVE_FRONTEND, clave(), multipartAlta(alta(sevilla())));

    assertThat(respuesta.estado()).isEqualTo(422);
    assertThat(respuesta.codigo()).isEqualTo("REQUISITOS_PENDIENTES");
    assertThat(respuesta.json().path("documentos").get(0).asString())
        .isEqualTo("SOLICITUD_FIRMADA");
    assertThat(respuesta.json().path("detail").asString()).contains("SOLICITUD_FIRMADA");
    assertThat(contar()).isEqualTo(total);
  }

  @Test
  void rechazaUnFicheroQueNoEsPdf() {
    var respuesta = crear(clave(), "MZ no soy un PDF".getBytes());

    assertThat(respuesta.estado()).isEqualTo(415);
    assertThat(respuesta.codigo()).isEqualTo("FICHERO_NO_PERMITIDO");
  }

  @Test
  void rechazaUnFicheroDeMasDeDiezMegas() {
    var grande = new byte[10 * 1024 * 1024 + 1];
    System.arraycopy(pdf(""), 0, grande, 0, pdf("").length);

    var respuesta = crear(clave(), grande);

    assertThat(respuesta.estado()).isEqualTo(413);
    assertThat(respuesta.codigo()).isEqualTo("FICHERO_DEMASIADO_GRANDE");
  }

  @Test
  void unaPeticionQueSuperaElLimiteTambienDaSuError() {
    var enorme = new byte[26 * 1024 * 1024];

    var respuesta = crear(clave(), enorme);

    assertThat(respuesta.estado()).isEqualTo(413);
    assertThat(respuesta.codigo()).isEqualTo("FICHERO_DEMASIADO_GRANDE");
  }

  @Test
  void unaPeticionIncompletaEsUn400QueDiceQueFalta() {
    var sinInteresado = alta(sevilla(), "SOLICITUD_FIRMADA");
    sinInteresado.remove("interesado");
    var sinProcedimiento = alta(sevilla(), "SOLICITUD_FIRMADA");
    sinProcedimiento.remove("procedimiento");
    var documentoNulo = alta(sevilla());
    documentoNulo.put("documentos", java.util.Arrays.asList((Object) null));

    for (var cuerpo : List.of(sinInteresado, sinProcedimiento, documentoNulo)) {
      var respuesta = enviarAlta(CLAVE_FRONTEND, clave(), multipartAlta(cuerpo, pdf("x")));

      assertThat(respuesta.estado()).isEqualTo(400);
      assertThat(respuesta.codigo()).isEqualTo("PETICION_NO_VALIDA");
      assertThat(respuesta.json().path("campos")).isNotEmpty();
    }
  }

  @Test
  void tiposYFicherosTienenQueCoincidirEnNumero() {
    var respuesta =
        enviarAlta(
            CLAVE_FRONTEND,
            clave(),
            multipartAlta(alta(sevilla(), "SOLICITUD_FIRMADA"), pdf("a"), pdf("b")));

    assertThat(respuesta.estado()).isEqualTo(400);
    assertThat(respuesta.codigo()).isEqualTo("PETICION_NO_VALIDA");
  }

  @Test
  void unValorImposibleSenalaSuCampo() {
    var cuerpo = alta(sevilla(), "SOLICITUD_FIRMADA");
    var interesado = JSON.convertValue(cuerpo.get("interesado"), Map.class);
    interesado.put("sexo", "OTRO");
    cuerpo.put("interesado", interesado);

    var respuesta = enviarAlta(CLAVE_FRONTEND, clave(), multipartAlta(cuerpo, pdf("x")));

    assertThat(respuesta.estado()).isEqualTo(400);
    assertThat(respuesta.codigo()).isEqualTo("PETICION_NO_VALIDA");
  }

  @Test
  void sinClaveDeIdempotenciaNoSeEscribe() {
    var respuesta =
        pedir(
            HttpMethod.POST,
            "/expedientes",
            CLAVE_FRONTEND,
            multipartAlta(alta(sevilla(), "SOLICITUD_FIRMADA"), pdf("x")),
            Map.of());

    assertThat(respuesta.estado()).isEqualTo(400);
    assertThat(respuesta.codigo()).isEqualTo("PETICION_NO_VALIDA");
  }

  @Test
  void elRestoDeEscriturasPidenLaVersion() {
    var creado = crear(clave(), pdf("version " + UUID.randomUUID())).json();

    var respuesta =
        escribir(
            HttpMethod.POST,
            "/expedientes/" + id(creado) + "/transiciones",
            Map.of("faseDestino", "VALORACION"));

    assertThat(respuesta.estado()).isEqualTo(400);
    assertThat(respuesta.json().path("campos").get(0).path("campo").asString())
        .isEqualTo("version");
  }

  @Test
  void unaVersionAntiguaEsUnConflicto() {
    var creado = crear(clave(), pdf("conflicto " + UUID.randomUUID())).json();

    var respuesta =
        escribir(
            HttpMethod.PUT,
            "/expedientes/" + id(creado) + "/fases/SOLICITUD/formulario",
            Map.of("version", 7, "datos", Map.of()));

    assertThat(respuesta.estado()).isEqualTo(409);
    assertThat(respuesta.codigo()).isEqualTo("CONFLICTO_VERSION");
  }

  @Test
  void seGuardaElFormularioYSeCorrigeElInteresado() {
    var creado = crear(clave(), pdf("edicion " + UUID.randomUUID())).json();
    var datos = Ejemplos.solicitud();
    datos.put("titulo", "Título corregido");

    var guardado =
        escribir(
            HttpMethod.PUT,
            "/expedientes/" + id(creado) + "/fases/SOLICITUD/formulario",
            Map.of("version", 0, "datos", datos));
    var corregido =
        escribir(
            HttpMethod.PUT,
            "/expedientes/" + id(creado) + "/interesado",
            Map.of("version", 1, "interesado", Ejemplos.interesado(sevilla())));

    assertThat(guardado.estado()).isEqualTo(200);
    assertThat(guardado.json().path("version").asInt()).isEqualTo(1);
    assertThat(corregido.estado()).isEqualTo(200);
    assertThat(corregido.json().path("version").asInt()).isEqualTo(2);
  }

  @Test
  void repetirUnaSubidaNoDuplicaElDocumento() {
    var creado = crear(clave(), pdf("subida " + UUID.randomUUID())).json();
    var clave = clave();
    var contenido = pdf("memoria " + UUID.randomUUID());
    var ruta = "/expedientes/" + id(creado) + "/documentos";

    var primero =
        pedir(
            HttpMethod.POST,
            ruta,
            CLAVE_FRONTEND,
            multipartDocumento(0, "MEMORIA_PROYECTO", "memoria.pdf", contenido),
            Map.of("Idempotency-Key", clave));
    var segundo =
        pedir(
            HttpMethod.POST,
            ruta,
            CLAVE_FRONTEND,
            multipartDocumento(0, "MEMORIA_PROYECTO", "memoria.pdf", contenido),
            Map.of("Idempotency-Key", clave));

    assertThat(primero.estado()).isEqualTo(201);
    assertThat(primero.json().path("documentoId").asString()).isNotBlank();
    assertThat(segundo.json()).isEqualTo(primero.json());
    assertThat(
            jdbc.queryForObject(
                """
                select count(*) from documento d
                join expediente_fase f on f.id = d.expediente_fase_id where f.expediente_id = ?
                """,
                Integer.class,
                id(creado)))
        .isEqualTo(2);
  }

  @Test
  void conLaClaveDeLaIaSeAnotaElAsistenteYLaAprobacion() {
    var creado = crear(clave(), pdf("asistente " + UUID.randomUUID())).json();
    var aprobacion = UUID.randomUUID();

    var respuesta =
        pedir(
            HttpMethod.PUT,
            "/expedientes/" + id(creado) + "/fases/SOLICITUD/formulario",
            CLAVE_IA,
            Map.of("version", 0, "datos", Map.of("titulo", "Propuesto por el asistente")),
            Map.of("Idempotency-Key", aprobacion.toString()));

    assertThat(respuesta.estado()).isEqualTo(200);
    assertThat(eventos(id(creado)))
        .extracting(e -> e.get("origen"), e -> e.get("aprobacion_id"), e -> e.get("usuario"))
        .containsExactly(
            org.assertj.core.groups.Tuple.tuple("MANUAL", null, "tramitador"),
            org.assertj.core.groups.Tuple.tuple("ASISTENTE", aprobacion, "tramitador"));
  }

  @Test
  void conLaClaveDeLaIaSinIdDeAprobacionNoSeEscribe() {
    var creado = crear(clave(), pdf("sin aprobacion " + UUID.randomUUID())).json();
    var aprobacion = UUID.randomUUID().toString();

    for (var clave : List.of("cualquiera", aprobacion.toUpperCase())) {
      var respuesta =
          pedir(
              HttpMethod.PUT,
              "/expedientes/" + id(creado) + "/fases/SOLICITUD/formulario",
              CLAVE_IA,
              Map.of("version", 0, "datos", Map.of()),
              Map.of("Idempotency-Key", clave));

      assertThat(respuesta.estado()).isEqualTo(400);
    }
    assertThat(eventos(id(creado))).hasSize(1);
  }

  private List<Map<String, Object>> eventos(UUID expedienteId) {
    return jdbc.queryForList(
        "select origen, aprobacion_id, usuario from evento_auditoria where expediente_id = ? order by id",
        expedienteId);
  }

  private Respuesta crear(String clave, byte[] solicitud) {
    return enviarAlta(
        CLAVE_FRONTEND, clave, multipartAlta(alta(sevilla(), "SOLICITUD_FIRMADA"), solicitud));
  }

  private Respuesta enviarAlta(String acceso, String clave, Object cuerpo) {
    return pedir(HttpMethod.POST, "/expedientes", acceso, cuerpo, Map.of("Idempotency-Key", clave));
  }

  private Respuesta escribir(HttpMethod metodo, String ruta, Object cuerpo) {
    return pedir(metodo, ruta, CLAVE_FRONTEND, cuerpo, Map.of("Idempotency-Key", clave()));
  }

  private static UUID id(JsonNode creado) {
    return UUID.fromString(creado.path("expedienteId").asString());
  }

  private int contar() {
    return jdbc.queryForObject("select count(*) from expediente", Integer.class);
  }

  private UUID sevilla() {
    return jdbc.queryForObject("select id from provincia where codigo = '41'", UUID.class);
  }
}
