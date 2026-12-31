import { HttpClient } from '@angular/common/http';
import { Component, inject, Signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { MatCardModule } from '@angular/material/card';
import { MatListModule } from '@angular/material/list';
import { catchError, map, Observable, of } from 'rxjs';

type Estado = 'comprobando' | 'disponible' | 'no-disponible';

const ETIQUETAS: Record<Estado, string> = {
  comprobando: 'Comprobando…',
  disponible: 'Disponible',
  'no-disponible': 'No disponible',
};

@Component({
  selector: 'app-estado-servicios',
  imports: [MatCardModule, MatListModule],
  templateUrl: './estado-servicios.html',
  styleUrl: './estado-servicios.scss',
})
export class EstadoServicios {
  private readonly http = inject(HttpClient);

  protected readonly etiquetas = ETIQUETAS;
  protected readonly servicios = [
    { nombre: 'expedientes-service', estado: this.comprobar('/api/actuator/health') },
    { nombre: 'ia-service', estado: this.comprobar('/ia/health') },
  ];

  private comprobar(url: string): Signal<Estado> {
    const estado$: Observable<Estado> = this.http.get<{ status: string }>(url).pipe(
      map(({ status }): Estado => (status === 'UP' ? 'disponible' : 'no-disponible')),
      catchError(() => of<Estado>('no-disponible')),
    );
    return toSignal(estado$, { initialValue: 'comprobando' });
  }
}
