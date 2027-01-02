import { Injectable } from '@angular/core';
import { Params } from '@angular/router';

/** Lo que el buscador necesita recordar al salir a otra pantalla y volver. */
@Injectable({ providedIn: 'root' })
export class MemoriaBuscador {
  /** Filtros y página de la última búsqueda. */
  parametros: Params = {};
  /** El expediente que se abrió, para devolverle el foco. */
  abierto: string | null = null;
  /** El número recién dado de alta, para avisar y resaltarlo. */
  creado: string | null = null;
}
