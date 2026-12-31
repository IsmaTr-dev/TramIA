package dev.tramia.validacion;

import static org.assertj.core.api.Assertions.assertThat;

import dev.tramia.comun.Fallo;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ReglasImportesTest {

  @Test
  void loSolicitadoNoSuperaElPresupuesto() {
    var solicitud = Map.<String, Object>of("presupuestoTotal", 100, "importeSolicitado", 100.01);

    assertThat(ReglasImportes.comprobar(solicitud, Map.of()))
        .extracting(Fallo::campo)
        .containsExactly("importeSolicitado");
  }

  @Test
  void loConcedidoNoSuperaLoSolicitado() {
    var solicitud = Map.<String, Object>of("presupuestoTotal", 100, "importeSolicitado", 80);

    assertThat(ReglasImportes.comprobar(solicitud, Map.of("importeConcedido", 81)))
        .extracting(Fallo::campo)
        .containsExactly("importeConcedido");
  }

  @Test
  void admiteImportesIgualesYSaltaLosQueNoEstan() {
    var solicitud = Map.<String, Object>of("presupuestoTotal", 100, "importeSolicitado", 100.00);

    assertThat(ReglasImportes.comprobar(solicitud, Map.of("importeConcedido", 100))).isEmpty();
    assertThat(ReglasImportes.comprobar(Map.of(), Map.of("importeConcedido", 100))).isEmpty();
  }
}
