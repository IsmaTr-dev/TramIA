package dev.tramia.expediente;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.tramia.Ejemplos;
import dev.tramia.comun.Actor;
import dev.tramia.comun.CodigoError;
import dev.tramia.comun.Fallo;
import dev.tramia.comun.Origen;
import java.time.Year;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class AltaExpedienteTest extends DominioTest {

  @Test
  void creaElExpedienteEnSolicitudConSusDatos() {
    var resultado = expedientes.crear(Ejemplos.alta(sevilla()), ANA, clave());

    var year = Year.now(ZoneId.of("Europe/Madrid"));
    assertThat(resultado.numero()).matches("SUB-" + year + "-\\d{6}");
    assertThat(resultado.fase()).isEqualTo("SOLICITUD");
    assertThat(resultado.version()).isZero();

    var fila =
        jdbc.queryForMap(
            """
            select e.version, e.creado_por, e.actualizado_por, f.codigo as fase, i.nif,
                   ef.datos ->> 'importeSolicitado' as importe, ef.cerrada_en,
                   (select count(*) from documento d where d.expediente_fase_id = ef.id) as docs
            from expediente e
            join fase f on f.id = e.fase_actual_id
            join interesado i on i.expediente_id = e.id
            join expediente_fase ef on ef.expediente_id = e.id and ef.fase_id = f.id
            where e.id = ?
            """,
            resultado.expedienteId());
    assertThat(fila)
        .containsEntry("fase", "SOLICITUD")
        .containsEntry("creado_por", ANA.usuario())
        .containsEntry("actualizado_por", ANA.usuario())
        .containsEntry("nif", "12345678Z")
        .containsEntry("docs", 1L)
        .containsEntry("cerrada_en", null);
    assertThat(Double.parseDouble((String) fila.get("importe"))).isEqualTo(8000.50);
  }

  @Test
  void losNumerosSonConsecutivos() {
    var primero = expedientes.crear(Ejemplos.alta(sevilla()), ANA, clave());
    var segundo = expedientes.crear(Ejemplos.alta(sevilla()), ANA, clave());

    assertThat(sufijo(segundo.numero())).isEqualTo(sufijo(primero.numero()) + 1);
  }

  @Test
  void dejaUnEventoConElOrigenYLaAprobacion() {
    var aprobacion = UUID.randomUUID();
    var asistente = new Actor("tramitadora-pruebas", Origen.ASISTENTE, aprobacion);

    var resultado = expedientes.crear(Ejemplos.alta(sevilla()), asistente, clave());

    var eventos =
        jdbc.queryForList(
            "select usuario, origen, accion, antes, despues::text, aprobacion_id from evento_auditoria where expediente_id = ?",
            resultado.expedienteId());
    assertThat(eventos).hasSize(1);
    assertThat(eventos.getFirst())
        .containsEntry("usuario", asistente.usuario())
        .containsEntry("origen", "ASISTENTE")
        .containsEntry("accion", "ALTA")
        .containsEntry("antes", null)
        .containsEntry("aprobacion_id", aprobacion);
    assertThat((String) eventos.getFirst().get("despues"))
        .contains(resultado.numero(), "Huerto urbano", "SOLICITUD_FIRMADA");
  }

  @Test
  void sinSolicitudFirmadaNoHayExpedienteNiSeGastaNumero() {
    var base = Ejemplos.alta(sevilla());
    var sinDocumento =
        new AltaExpediente(
            base.procedimiento(),
            base.interesado(),
            base.datos(),
            List.of(Ejemplos.documento("MEMORIA_PROYECTO")));
    var antes = List.of(contar("expediente"), contar("evento_auditoria"), ultimoNumero());

    var error =
        error(
            CodigoError.REQUISITOS_PENDIENTES, () -> expedientes.crear(sinDocumento, ANA, clave()));

    assertThat(error.documentos()).containsExactly("SOLICITUD_FIRMADA");
    assertThat(List.of(contar("expediente"), contar("evento_auditoria"), ultimoNumero()))
        .isEqualTo(antes);
  }

  @Test
  void unCampoVacioCuentaComoQueFalta() {
    var datos = Ejemplos.solicitud();
    datos.put("titulo", "  ");
    datos.remove("descripcion");

    var error =
        error(
            CodigoError.REQUISITOS_PENDIENTES,
            () -> expedientes.crear(altaCon(datos), ANA, clave()));

    assertThat(error.campos())
        .extracting(Fallo::campo)
        .containsExactlyInAnyOrder("titulo", "descripcion");
  }

  @Test
  void rechazaUnInteresadoNoValido() {
    var base = Ejemplos.alta(UUID.randomUUID());

    var error = error(CodigoError.DATOS_NO_VALIDOS, () -> expedientes.crear(base, ANA, clave()));

    assertThat(error.campos()).extracting(Fallo::campo).containsExactly("provinciaId");
  }

  @Test
  void rechazaValoresErroneosYSolicitarMasQueElPresupuesto() {
    var datos = Ejemplos.solicitud();
    datos.put("importeSolicitado", 20000);

    var error =
        error(
            CodigoError.FORMULARIO_NO_VALIDO,
            () -> expedientes.crear(altaCon(datos), ANA, clave()));

    assertThat(error.campos()).extracting(Fallo::campo).containsExactly("importeSolicitado");
  }

  @Test
  void rechazaUnDocumentoQueSolicitudNoPermite() {
    var base = Ejemplos.alta(sevilla());
    var conResolucion =
        new AltaExpediente(
            base.procedimiento(),
            base.interesado(),
            base.datos(),
            List.of(Ejemplos.documento("SOLICITUD_FIRMADA"), Ejemplos.documento("RESOLUCION")));

    error(CodigoError.DOCUMENTO_NO_PERMITIDO, () -> expedientes.crear(conResolucion, ANA, clave()));
  }

  @Test
  void repetirElAltaConLaMismaClaveDevuelveElMismoExpediente() {
    var alta = Ejemplos.alta(sevilla());
    var clave = clave();
    var primero = expedientes.crear(alta, ANA, clave);
    var total = contar("expediente");

    var segundo = expedientes.crear(alta, ANA, clave);

    assertThat(segundo).isEqualTo(primero);
    assertThat(contar("expediente")).isEqualTo(total);
  }

  @Test
  void reutilizarLaClaveConOtroContenidoEsUnError() {
    var clave = clave();
    expedientes.crear(Ejemplos.alta(sevilla()), ANA, clave);
    var datos = Ejemplos.solicitud();
    datos.put("titulo", "Otro proyecto");

    error(CodigoError.CLAVE_REUTILIZADA, () -> expedientes.crear(altaCon(datos), ANA, clave));
  }

  @Test
  void dosAltasSimultaneasConLaMismaClaveCreanUnSoloExpediente() throws Exception {
    var alta = Ejemplos.alta(sevilla());
    var clave = clave();
    var total = contar("expediente");

    try (var hilos = Executors.newFixedThreadPool(4)) {
      var resultados =
          hilos.invokeAll(
              IntStream.range(0, 4)
                  .<java.util.concurrent.Callable<ResultadoOperacion>>mapToObj(
                      i -> () -> expedientes.crear(alta, ANA, clave))
                  .toList());
      var numeros = new java.util.HashSet<String>();
      for (var resultado : resultados) {
        numeros.add(resultado.get().numero());
      }
      assertThat(numeros).hasSize(1);
    }
    assertThat(contar("expediente")).isEqualTo(total + 1);
  }

  @Test
  void siFallaLaAuditoriaNoQuedaNada() {
    var dueno = comoDueno();
    dueno.execute(
        "create function fallar() returns trigger language plpgsql as $$ begin raise 'auditoría caída'; end $$");
    dueno.execute(
        "create trigger fallo before insert on evento_auditoria for each row execute function fallar()");
    var antes = List.of(contar("expediente"), contar("interesado"), ultimoNumero());

    try {
      assertThatThrownBy(() -> expedientes.crear(Ejemplos.alta(sevilla()), ANA, clave()))
          .hasStackTraceContaining("auditoría caída");
    } finally {
      dueno.execute("drop trigger fallo on evento_auditoria");
      dueno.execute("drop function fallar()");
    }

    assertThat(List.of(contar("expediente"), contar("interesado"), ultimoNumero()))
        .isEqualTo(antes);
  }

  @Test
  void laAplicacionNoPuedeAlterarLaAuditoria() {
    for (var sql :
        List.of(
            "update evento_auditoria set usuario = 'otro'",
            "delete from evento_auditoria",
            "truncate evento_auditoria")) {
      assertThatThrownBy(() -> jdbc.execute(sql))
          .as(sql)
          .hasStackTraceContaining("permission denied");
    }
  }

  private AltaExpediente altaCon(Map<String, Object> datos) {
    var base = Ejemplos.alta(sevilla());
    return new AltaExpediente(base.procedimiento(), base.interesado(), datos, base.documentos());
  }

  private static int sufijo(String numero) {
    return Integer.parseInt(numero.substring(numero.lastIndexOf('-') + 1));
  }
}
