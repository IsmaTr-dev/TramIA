package dev.tramia.almacen;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import dev.tramia.comun.CodigoError;
import dev.tramia.comun.ErrorDominio;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AlmacenEnDiscoTest {

  @TempDir Path directorio;

  private static final byte[] PDF = "%PDF-1.7 contenido".getBytes(StandardCharsets.US_ASCII);

  @Test
  void laRutaSaleDelContenido() throws Exception {
    var almacen = new AlmacenEnDisco(directorio, 100);

    var guardado = almacen.guardar(flujo(PDF));

    var sha = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(PDF));
    assertThat(guardado.sha256()).isEqualTo(sha);
    assertThat(guardado.tamanoBytes()).isEqualTo(PDF.length);
    assertThat(guardado.ruta())
        .isEqualTo(sha.substring(0, 2) + "/" + sha.substring(2, 4) + "/" + sha);
    try (var leido = almacen.leer(guardado.ruta())) {
      assertThat(leido.readAllBytes()).isEqualTo(PDF);
    }
  }

  @Test
  void elMismoContenidoSeGuardaUnaVez() throws IOException {
    var almacen = new AlmacenEnDisco(directorio, 100);

    var primero = almacen.guardar(flujo(PDF));
    var segundo = almacen.guardar(flujo(PDF));

    assertThat(segundo).isEqualTo(primero);
    assertThat(ficheros()).isEqualTo(1);
  }

  @Test
  void rechazaLoQueNoEsUnPdf() throws IOException {
    var almacen = new AlmacenEnDisco(directorio, 100);

    for (var contenido : new String[] {"MZ ejecutable", "%PD", ""}) {
      var error =
          catchThrowableOfType(
              ErrorDominio.class,
              () -> almacen.guardar(flujo(contenido.getBytes(StandardCharsets.US_ASCII))));
      assertThat(error.codigo()).isEqualTo(CodigoError.FICHERO_NO_PERMITIDO);
    }
    assertThat(ficheros()).isZero();
  }

  @Test
  void rechazaUnFicheroDemasiadoGrande() throws IOException {
    var almacen = new AlmacenEnDisco(directorio, PDF.length - 1);

    var error = catchThrowableOfType(ErrorDominio.class, () -> almacen.guardar(flujo(PDF)));

    assertThat(error.codigo()).isEqualTo(CodigoError.FICHERO_DEMASIADO_GRANDE);
    assertThat(ficheros()).isZero();
  }

  private long ficheros() throws IOException {
    try (var rutas = Files.walk(directorio)) {
      return rutas.filter(Files::isRegularFile).count();
    }
  }

  private static InputStream flujo(byte[] contenido) {
    return new ByteArrayInputStream(contenido);
  }
}
