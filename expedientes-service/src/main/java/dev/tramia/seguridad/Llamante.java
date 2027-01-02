package dev.tramia.seguridad;

/** Quién llama, según la clave que presenta. */
public enum Llamante {
  FRONTEND(true),
  IA(true),
  MCP(false);

  private final boolean escribe;

  Llamante(boolean escribe) {
    this.escribe = escribe;
  }

  boolean escribe() {
    return escribe;
  }
}
