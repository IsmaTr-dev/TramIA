import { Component, computed, inject, signal, viewChild } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { RouterLink } from '@angular/router';
import { forkJoin, Subscription } from 'rxjs';
import { DefinicionProcedimiento, ProvinciaCatalogo } from '../../api';
import { CAMPOS_CON_BORDE } from '../../comun/campos';
import { Catalogo } from '../../comun/catalogo';
import { leerError } from '../../comun/errores';
import { Titulo } from '../../comun/titulo';
import { MemoriaBuscador } from '../memoria';
import { AltaFormulario } from './alta-formulario';

/** Espera a los catálogos, sin los que no hay formulario. */
@Component({
  selector: 'app-alta',
  providers: [CAMPOS_CON_BORDE],
  imports: [AltaFormulario, MatButtonModule, MatProgressBarModule, RouterLink, Titulo],
  template: `
    <a class="enlace volver" routerLink="/expedientes" [queryParams]="filtros"
      >Volver a expedientes</a
    >
    <div class="titular">
      <h1 appTitulo>{{ titulo() }}</h1>
    </div>
    @if (catalogos(); as c) {
      <app-alta-formulario [procedimiento]="c.procedimiento" [provincias]="c.provincias" />
    } @else if (error(); as mensaje) {
      <div class="hoja vacio" role="alert">
        <p>{{ mensaje }}</p>
        <button matButton="outlined" type="button" (click)="cargar()">Reintentar</button>
      </div>
    } @else {
      <mat-progress-bar mode="indeterminate" aria-label="Cargando el formulario" />
    }
  `,
})
export class Alta {
  private readonly catalogo = inject(Catalogo);
  private readonly formulario = viewChild(AltaFormulario);
  private peticion?: Subscription;

  protected readonly filtros = inject(MemoriaBuscador).parametros;
  protected readonly catalogos = signal<{
    procedimiento: DefinicionProcedimiento;
    provincias: ProvinciaCatalogo[];
  } | null>(null);
  protected readonly error = signal<string | null>(null);
  protected readonly titulo = computed(() => {
    const nombre = this.catalogos()?.procedimiento.nombre.toLowerCase();
    return nombre ? `Nuevo expediente de ${nombre}` : 'Nuevo expediente';
  });

  constructor() {
    this.cargar();
  }

  protected cargar(): void {
    this.error.set(null);
    this.peticion?.unsubscribe();
    this.peticion = forkJoin({
      procedimiento: this.catalogo.procedimiento(),
      provincias: this.catalogo.provincias(),
    }).subscribe({
      next: (catalogos) => this.catalogos.set(catalogos),
      error: (error) => this.error.set(leerError(error).mensaje),
    });
  }

  puedeSalir(): boolean | Promise<boolean> {
    return this.formulario()?.puedeSalir() ?? true;
  }
}
