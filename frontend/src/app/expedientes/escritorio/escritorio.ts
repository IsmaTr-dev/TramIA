import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Titulo } from '../../comun/titulo';
import { MemoriaBuscador } from '../memoria';

/** El escritorio de tramitación llega en el bloque 5. */
@Component({
  selector: 'app-escritorio',
  imports: [RouterLink, Titulo],
  template: `
    <a class="enlace volver" routerLink="/expedientes" [queryParams]="filtros"
      >Volver a expedientes</a
    >
    <div class="titular"><h1 appTitulo>Escritorio de tramitación</h1></div>
    <div class="hoja vacio">TBA</div>
  `,
})
export class Escritorio {
  protected readonly filtros = inject(MemoriaBuscador).parametros;
}
