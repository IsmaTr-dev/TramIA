package dev.tramia.comun;

import java.util.UUID;

/**
 * Quién hace una operación y desde dónde.
 *
 * @param aprobacionId solo en las acciones del asistente
 */
public record Actor(String usuario, Origen origen, UUID aprobacionId) {

  public static Actor manual(String usuario) {
    return new Actor(usuario, Origen.MANUAL, null);
  }
}
