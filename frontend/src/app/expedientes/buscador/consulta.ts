import { Params } from '@angular/router';

export interface Filtros {
  numero: string;
  nif: string;
  nombre: string;
  fase: string;
}

export interface Consulta {
  filtros: Filtros;
  /** Empieza en 0, como en la API. */
  page: number;
  size: number;
}

export const SIN_FILTROS: Filtros = { numero: '', nif: '', nombre: '', fase: '' };
export const TAMANOS = [15, 30, 50, 100];

/** La URL la puede escribir cualquiera: lo que no valga se cambia por el valor por defecto. */
export function leerConsulta(parametros: Params): Consulta {
  const texto = (nombre: string): string => [parametros[nombre]].flat()[0] ?? '';
  const page = /^\d{1,6}$/.test(texto('page')) ? Number(texto('page')) : 0;
  const size = Number(texto('size'));
  return {
    filtros: {
      numero: texto('numero'),
      nif: texto('nif'),
      nombre: texto('nombre'),
      fase: texto('fase'),
    },
    page,
    size: TAMANOS.includes(size) ? size : TAMANOS[0],
  };
}

/** Los mismos nombres que la API, sin lo que ya va por defecto. */
export function parametrosDe({ filtros, page, size }: Consulta): Params {
  const parametros: Params = {};
  for (const [nombre, valor] of Object.entries(filtros)) {
    if (valor.trim()) {
      parametros[nombre] = valor.trim();
    }
  }
  if (page > 0) {
    parametros['page'] = page;
  }
  if (size !== TAMANOS[0]) {
    parametros['size'] = size;
  }
  return parametros;
}
