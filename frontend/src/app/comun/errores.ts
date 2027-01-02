import { HttpErrorResponse } from '@angular/common/http';
import { Fallo, Problema } from '../api';

export interface ErrorApi {
  /** El del ProblemDetail, o null si quien respondió no fue el servicio. */
  codigo: string | null;
  mensaje: string;
  campos: Fallo[];
  documentos: string[];
}

export function leerError(error: unknown): ErrorApi {
  const sinDetalle = { codigo: null, campos: [], documentos: [] };
  if (!(error instanceof HttpErrorResponse)) {
    return { ...sinDetalle, mensaje: 'La petición ha fallado.' };
  }
  if (esProblema(error.error)) {
    const { codigo, detail, campos, documentos } = error.error;
    return { codigo, mensaje: detail, campos, documentos };
  }
  // Sin ProblemDetail responde el proxy, o no responde nadie
  if (error.status === 413) {
    return { ...sinDetalle, mensaje: 'Los ficheros superan el tamaño admitido.' };
  }
  if (error.status === 0 || error.status >= 500) {
    return { ...sinDetalle, mensaje: 'No se puede contactar con el servicio.' };
  }
  return { ...sinDetalle, mensaje: 'La petición ha fallado.' };
}

function esProblema(cuerpo: unknown): cuerpo is Problema {
  const problema = cuerpo as Partial<Problema> | null;
  return typeof problema?.codigo === 'string' && Array.isArray(problema.campos);
}
