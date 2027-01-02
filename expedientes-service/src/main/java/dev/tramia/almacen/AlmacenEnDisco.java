package dev.tramia.almacen;

import dev.tramia.comun.CodigoError;
import dev.tramia.comun.ErrorDominio;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HexFormat;

/** La ruta sale del SHA-256 del contenido, nunca del nombre que trae el fichero. */
class AlmacenEnDisco implements AlmacenDocumentos {

  private static final byte[] CABECERA_PDF = "%PDF-".getBytes(StandardCharsets.US_ASCII);

  private final Path directorio;
  private final long maximoBytes;

  AlmacenEnDisco(Path directorio, long maximoBytes) {
    this.directorio = directorio;
    this.maximoBytes = maximoBytes;
  }

  @Override
  public FicheroGuardado guardar(InputStream contenido) {
    try {
      Files.createDirectories(directorio);
      var temporal = Files.createTempFile(directorio, "subida-", ".tmp");
      try {
        return guardar(contenido, temporal);
      } finally {
        Files.deleteIfExists(temporal);
      }
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  @Override
  public InputStream leer(String ruta) {
    try {
      return Files.newInputStream(directorio.resolve(ruta));
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  private FicheroGuardado guardar(InputStream contenido, Path temporal) throws IOException {
    var cabecera = contenido.readNBytes(CABECERA_PDF.length);
    if (!Arrays.equals(cabecera, CABECERA_PDF)) {
      throw new ErrorDominio(
          CodigoError.FICHERO_NO_PERMITIDO, "El fichero no es un PDF: solo se admiten PDF");
    }
    var resumen = sha256();
    long total = cabecera.length;
    try (var salida = Files.newOutputStream(temporal)) {
      escribir(salida, resumen, cabecera, cabecera.length);
      var bloque = new byte[8192];
      for (var leidos = contenido.read(bloque); leidos != -1; leidos = contenido.read(bloque)) {
        total += leidos;
        if (total > maximoBytes) {
          break;
        }
        escribir(salida, resumen, bloque, leidos);
      }
    }
    if (total > maximoBytes) {
      throw new ErrorDominio(
          CodigoError.FICHERO_DEMASIADO_GRANDE,
          "El fichero supera los " + maximoBytes + " bytes admitidos");
    }
    var sha = HexFormat.of().formatHex(resumen.digest());
    var ruta = sha.substring(0, 2) + "/" + sha.substring(2, 4) + "/" + sha;
    var destino = directorio.resolve(ruta);
    Files.createDirectories(destino.getParent());
    Files.move(
        temporal, destino, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
    return new FicheroGuardado(ruta, sha, total);
  }

  private static void escribir(OutputStream salida, MessageDigest resumen, byte[] datos, int largo)
      throws IOException {
    salida.write(datos, 0, largo);
    resumen.update(datos, 0, largo);
  }

  private static MessageDigest sha256() {
    try {
      return MessageDigest.getInstance("SHA-256");
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }
}
