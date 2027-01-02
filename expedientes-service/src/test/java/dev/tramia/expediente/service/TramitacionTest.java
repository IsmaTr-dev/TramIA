package dev.tramia.expediente.service;

import static org.assertj.core.api.Assertions.assertThat;

import dev.tramia.Ejemplos;
import dev.tramia.comun.CodigoError;
import dev.tramia.comun.Fallo;
import dev.tramia.expediente.dto.ResultadoOperacion;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TramitacionTest extends DominioTest {

  private static final Map<String, Object> VALORACION =
      Map.of("puntuacion", 80, "informe", "Cumple las bases", "propuesta", "FAVORABLE");

  private UUID id;
  private int version;

  @BeforeEach
  void crear() {
    id = altas.crear(Ejemplos.alta(sevilla()), ANA, clave()).expedienteId();
    version = 0;
  }

  @Test
  void seTramitaHastaElCierreConResolucionConcedida() {
    completarSolicitudYValoracion();
    guardar(
        "RESOLUCION",
        Map.of(
            "sentido", "CONCEDIDA",
            "importeConcedido", 7500,
            "fecha", "2027-01-15",
            "motivacion", "Puntuación suficiente"));
    registrar("RESOLUCION");

    var resultado = avanzar("CIERRE");

    assertThat(resultado.fase()).isEqualTo("CIERRE");
    assertThat(resultado.version()).isEqualTo(version);
    assertThat(
            jdbc.queryForList(
                """
                select f.codigo || ':' || (ef.cerrada_en is not null) || ':' || coalesce(ef.cerrada_por, '-')
                from expediente_fase ef join fase f on f.id = ef.fase_id
                where ef.expediente_id = ? order by f.orden
                """,
                String.class,
                id))
        .containsExactly(
            "SOLICITUD:true:" + ANA.usuario(),
            "VALORACION:true:" + ANA.usuario(),
            "RESOLUCION:true:" + ANA.usuario(),
            "CIERRE:false:-");
    assertThat(acciones())
        .containsExactly(
            "ALTA",
            "FASE_AVANZADA",
            "FORMULARIO_GUARDADO",
            "DOCUMENTO_REGISTRADO",
            "FASE_AVANZADA",
            "FORMULARIO_GUARDADO",
            "DOCUMENTO_REGISTRADO",
            "FASE_AVANZADA");
    assertThat(tramitacion.requisitosPendientes(id)).isEmpty();
  }

  @Test
  void seTramitaHastaElCierreConResolucionDenegada() {
    completarSolicitudYValoracion();
    guardar(
        "RESOLUCION",
        Map.of("sentido", "DENEGADA", "fecha", "2027-01-15", "motivacion", "Sin crédito"));
    registrar("RESOLUCION");

    assertThat(avanzar("CIERRE").fase()).isEqualTo("CIERRE");
  }

  @Test
  void loPendienteYElRechazoDelAvanceCoinciden() {
    avanzar("VALORACION");

    var pendientes = tramitacion.requisitosPendientes(id);
    var error = error(CodigoError.REQUISITOS_PENDIENTES, () -> avanzar("RESOLUCION"));

    assertThat(pendientes).hasSize(1);
    assertThat(pendientes.getFirst().faseDestino()).isEqualTo("RESOLUCION");
    assertThat(pendientes.getFirst().campos())
        .extracting(Fallo::campo)
        .containsExactlyInAnyOrder("datos.puntuacion", "datos.informe", "datos.propuesta");
    assertThat(pendientes.getFirst().documentos()).containsExactly("INFORME_VALORACION");
    assertThat(error.campos()).isEqualTo(pendientes.getFirst().campos());
    assertThat(error.documentos()).isEqualTo(pendientes.getFirst().documentos());
  }

  @Test
  void noSeAvanzaSinElDocumentoAunqueElFormularioEsteCompleto() {
    avanzar("VALORACION");
    guardar("VALORACION", VALORACION);

    var error = error(CodigoError.REQUISITOS_PENDIENTES, () -> avanzar("RESOLUCION"));

    assertThat(error.campos()).isEmpty();
    assertThat(error.documentos()).containsExactly("INFORME_VALORACION");
  }

  @Test
  void noSeAvanzaSinElFormularioAunqueEsteElDocumento() {
    avanzar("VALORACION");
    registrar("INFORME_VALORACION");

    var error = error(CodigoError.REQUISITOS_PENDIENTES, () -> avanzar("RESOLUCION"));

    assertThat(error.campos()).hasSize(3);
    assertThat(error.documentos()).isEmpty();
  }

  @Test
  void unAvanceRechazadoNoCambiaNada() {
    avanzar("VALORACION");
    var eventos = acciones().size();

    error(CodigoError.REQUISITOS_PENDIENTES, () -> avanzar("RESOLUCION"));

    assertThat(acciones()).hasSize(eventos);
    assertThat(
            jdbc.queryForObject("select version from expediente where id = ?", Integer.class, id))
        .isEqualTo(version);
  }

  @Test
  void noSePuedeSaltarUnaFaseNiSalirDelCierre() {
    error(CodigoError.TRANSICION_NO_PERMITIDA, () -> avanzar("RESOLUCION"));
    completarSolicitudYValoracion();
    guardar(
        "RESOLUCION",
        Map.of("sentido", "DENEGADA", "fecha", "2027-01-15", "motivacion", "Sin crédito"));
    registrar("RESOLUCION");
    avanzar("CIERRE");

    error(CodigoError.TRANSICION_NO_PERMITIDA, () -> avanzar("SOLICITUD"));
    // Un expediente cerrado no admite ningún cambio
    error(CodigoError.FASE_NO_EDITABLE, () -> guardar("CIERRE", Map.of()));
  }

  @Test
  void unaFaseCerradaYaNoSeEdita() {
    avanzar("VALORACION");

    error(CodigoError.FASE_NO_EDITABLE, () -> guardar("SOLICITUD", Ejemplos.solicitud()));
  }

  @Test
  void noSeConcedeMasDeLoSolicitado() {
    completarSolicitudYValoracion();

    var error =
        error(
            CodigoError.FORMULARIO_NO_VALIDO,
            () -> guardar("RESOLUCION", Map.of("importeConcedido", 9000)));

    assertThat(error.campos()).extracting(Fallo::campo).containsExactly("datos.importeConcedido");
  }

  @Test
  void unReintentoDelAvanceNoAvanzaDosVeces() {
    var clave = clave();
    var primero = tramitacion.avanzar(id, "VALORACION", 0, ANA, clave);

    var reintento = tramitacion.avanzar(id, "VALORACION", 0, ANA, clave);

    assertThat(reintento).isEqualTo(primero);
    assertThat(acciones()).containsExactly("ALTA", "FASE_AVANZADA");
  }

  private void completarSolicitudYValoracion() {
    avanzar("VALORACION");
    guardar("VALORACION", VALORACION);
    registrar("INFORME_VALORACION");
    avanzar("RESOLUCION");
  }

  private void guardar(String fase, Map<String, Object> datos) {
    version = ediciones.guardarFormulario(id, fase, version, datos, ANA, clave()).version();
  }

  private void registrar(String tipo) {
    version =
        ediciones.registrarDocumento(id, version, Ejemplos.documento(tipo), ANA, clave()).version();
  }

  private ResultadoOperacion avanzar(String destino) {
    var resultado = tramitacion.avanzar(id, destino, version, ANA, clave());
    version = resultado.version();
    return resultado;
  }

  private List<String> acciones() {
    return jdbc.queryForList(
        "select accion from evento_auditoria where expediente_id = ? order by id",
        String.class,
        id);
  }
}
