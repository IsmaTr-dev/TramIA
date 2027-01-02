package dev.tramia.almacen;

import java.io.InputStream;

/** Dónde se guardan los ficheros. Su ficha la lleva el dominio. */
public interface AlmacenDocumentos {

  /**
   * Guarda un PDF. Falla si no lo es o si pasa del tamaño admitido. El mismo contenido da siempre
   * el mismo resultado, para que reintentar una subida no cambie nada.
   */
  FicheroGuardado guardar(InputStream contenido);

  InputStream leer(String ruta);
}
