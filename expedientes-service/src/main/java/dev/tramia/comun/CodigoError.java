package dev.tramia.comun;

/** Códigos estables: la API y el asistente se guían por ellos, no por el texto. */
public enum CodigoError {
  TRANSICION_NO_PERMITIDA,
  REQUISITOS_PENDIENTES,
  FORMULARIO_NO_VALIDO,
  DATOS_NO_VALIDOS,
  DOCUMENTO_NO_PERMITIDO,
  FASE_NO_EDITABLE,
  CONFLICTO_VERSION,
  CLAVE_REUTILIZADA,
  NO_ENCONTRADO
}
