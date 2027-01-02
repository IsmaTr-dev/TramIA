package dev.tramia.expediente.service;

import static org.assertj.core.api.Assertions.assertThat;

import dev.tramia.Ejemplos;
import dev.tramia.comun.Actor;
import dev.tramia.comun.CodigoError;
import dev.tramia.comun.Fallo;
import dev.tramia.expediente.dto.DatosInteresado;
import dev.tramia.expediente.dto.ResultadoOperacion;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class EdicionExpedienteTest extends DominioTest {

  private UUID id;

  @BeforeEach
  void crear() {
    id = altas.crear(Ejemplos.alta(sevilla()), ANA, clave()).expedienteId();
  }

  @Test
  void guardaElFormularioAunqueEsteIncompletoYSubeLaVersion() {
    var resultado =
        ediciones.guardarFormulario(
            id, "SOLICITUD", 0, Map.of("titulo", "Nuevo título", "descripcion", ""), ANA, clave());

    assertThat(resultado.version()).isEqualTo(1);
    assertThat(datos()).contains("Nuevo título").doesNotContain("descripcion", "presupuesto");
    assertThat(
            jdbc.queryForObject("select version from expediente where id = ?", Integer.class, id))
        .isEqualTo(1);
  }

  @Test
  void anotaQuienHizoElUltimoCambioSinTocarQuienLoCreo() {
    ediciones.guardarFormulario(
        id, "SOLICITUD", 0, Ejemplos.solicitud(), Actor.manual("otra-tramitadora"), clave());

    var fila =
        jdbc.queryForMap(
            "select creado_por, actualizado_por, actualizado_en > creado_en as posterior from expediente where id = ?",
            id);
    assertThat(fila)
        .containsEntry("creado_por", ANA.usuario())
        .containsEntry("actualizado_por", "otra-tramitadora")
        .containsEntry("posterior", true);
  }

  @Test
  void elEventoSoloGuardaLoQueCambia() {
    var datos = Ejemplos.solicitud();
    datos.put("titulo", "Nuevo título");

    ediciones.guardarFormulario(id, "SOLICITUD", 0, datos, ANA, clave());

    assertThat(ultimoEvento("antes")).isEqualTo("{\"titulo\": \"Huerto urbano\"}");
    assertThat(ultimoEvento("despues")).isEqualTo("{\"titulo\": \"Nuevo título\"}");
  }

  @Test
  void noGuardaValoresErroneos() {
    var error =
        error(
            CodigoError.FORMULARIO_NO_VALIDO,
            () ->
                ediciones.guardarFormulario(
                    id, "SOLICITUD", 0, Map.of("fechaInicioPrevista", "mañana"), ANA, clave()));

    assertThat(error.campos())
        .extracting(Fallo::campo)
        .containsExactly("datos.fechaInicioPrevista");
    assertThat(datos()).contains("Huerto urbano");
  }

  @Test
  void soloSeEditaLaFaseActual() {
    error(
        CodigoError.FASE_NO_EDITABLE,
        () ->
            ediciones.guardarFormulario(
                id, "VALORACION", 0, Map.of("puntuacion", 1), ANA, clave()));
  }

  @Test
  void corrigeElInteresadoYAnotaElCambio() {
    var corregido = conMunicipio("Utrera");

    var resultado = ediciones.corregirInteresado(id, 0, corregido, ANA, clave());

    assertThat(resultado.version()).isEqualTo(1);
    assertThat(ultimoEvento("antes")).isEqualTo("{\"municipio\": \"Dos Hermanas\"}");
    assertThat(ultimoEvento("despues")).isEqualTo("{\"municipio\": \"Utrera\"}");
  }

  @Test
  void elInteresadoSoloSeCorrigeEnSolicitud() {
    comoDueno()
        .update(
            """
            update expediente e set fase_actual_id = f.id from fase f
            where f.procedimiento_version_id = e.procedimiento_version_id
              and f.codigo = 'VALORACION' and e.id = ?
            """,
            id);

    error(
        CodigoError.FASE_NO_EDITABLE,
        () -> ediciones.corregirInteresado(id, 0, conMunicipio("Utrera"), ANA, clave()));
  }

  @Test
  void registraUnDocumentoPermitidoSinBorrarElAnterior() {
    var resultado =
        ediciones.registrarDocumento(id, 0, Ejemplos.documento("SOLICITUD_FIRMADA"), ANA, clave());

    assertThat(resultado.documentoId()).isNotNull();
    assertThat(resultado.version()).isEqualTo(1);
    assertThat(documentosDelExpediente()).isEqualTo(2);
  }

  @Test
  void rechazaUnDocumentoQueLaFaseNoPermite() {
    error(
        CodigoError.DOCUMENTO_NO_PERMITIDO,
        () -> ediciones.registrarDocumento(id, 0, Ejemplos.documento("RESOLUCION"), ANA, clave()));

    assertThat(documentosDelExpediente()).isEqualTo(1);
  }

  @Test
  void conUnaVersionAtrasadaHayConflicto() {
    ediciones.corregirInteresado(id, 0, conMunicipio("Utrera"), ANA, clave());

    error(
        CodigoError.CONFLICTO_VERSION,
        () -> ediciones.corregirInteresado(id, 0, conMunicipio("Carmona"), ANA, clave()));
  }

  @Test
  void deDosEdicionesSimultaneasUnaGanaYLaOtraRecibeConflicto() throws Exception {
    try (var hilos = Executors.newFixedThreadPool(2)) {
      List<Callable<ResultadoOperacion>> intentos =
          List.of(
              () -> ediciones.corregirInteresado(id, 0, conMunicipio("Utrera"), ANA, clave()),
              () -> ediciones.corregirInteresado(id, 0, conMunicipio("Carmona"), ANA, clave()));
      var bien = 0;
      var conflictos = 0;
      for (var resultado : hilos.invokeAll(intentos)) {
        try {
          resultado.get();
          bien++;
        } catch (ExecutionException e) {
          assertThat(e.getCause()).hasMessageContaining("ha cambiado");
          conflictos++;
        }
      }
      assertThat(bien).isEqualTo(1);
      assertThat(conflictos).isEqualTo(1);
    }
  }

  @Test
  void unReintentoDevuelveElResultadoOriginalYNoUnConflicto() {
    var clave = clave();
    var documento = Ejemplos.documento("MEMORIA_PROYECTO");
    var primero = ediciones.registrarDocumento(id, 0, documento, ANA, clave);

    var reintento = ediciones.registrarDocumento(id, 0, documento, ANA, clave);

    assertThat(reintento).isEqualTo(primero);
    assertThat(documentosDelExpediente()).isEqualTo(2);
  }

  @Test
  void unExpedienteQueNoExisteNoSeEncuentra() {
    error(
        CodigoError.NO_ENCONTRADO,
        () ->
            ediciones.corregirInteresado(
                UUID.randomUUID(), 0, conMunicipio("Utrera"), ANA, clave()));
  }

  private DatosInteresado conMunicipio(String municipio) {
    var base = Ejemplos.interesado(sevilla());
    return new DatosInteresado(
        base.nif(),
        base.nombre(),
        base.apellidos(),
        base.sexo(),
        base.provinciaId(),
        municipio,
        base.codigoPostal(),
        base.calle(),
        base.numero(),
        base.piso(),
        base.letra(),
        base.email(),
        base.telefono());
  }

  private String datos() {
    return jdbc.queryForObject(
        "select datos::text from expediente_fase where expediente_id = ?", String.class, id);
  }

  private int documentosDelExpediente() {
    return jdbc.queryForObject(
        "select count(*) from documento d join expediente_fase f on f.id = d.expediente_fase_id where f.expediente_id = ?",
        Integer.class,
        id);
  }

  private String ultimoEvento(String columna) {
    return jdbc.queryForObject(
        "select "
            + columna
            + "::text from evento_auditoria where expediente_id = ? order by id desc limit 1",
        String.class,
        id);
  }
}
