import { inject, Injectable } from '@angular/core';
import { catchError, Observable, shareReplay, throwError } from 'rxjs';
import { CatalogosService, DefinicionProcedimiento, ProvinciaCatalogo } from '../api';

/** El único procedimiento de la v1. */
export const PROCEDIMIENTO = 'SUB';

/** Lo que no cambia mientras la aplicación está abierta: se pide una vez. */
@Injectable({ providedIn: 'root' })
export class Catalogo {
  private readonly api = inject(CatalogosService);
  private procedimiento$?: Observable<DefinicionProcedimiento>;
  private provincias$?: Observable<ProvinciaCatalogo[]>;

  procedimiento(): Observable<DefinicionProcedimiento> {
    return (this.procedimiento$ ??= this.recordar(
      this.api.obtenerProcedimiento(PROCEDIMIENTO),
      () => (this.procedimiento$ = undefined),
    ));
  }

  provincias(): Observable<ProvinciaCatalogo[]> {
    return (this.provincias$ ??= this.recordar(
      this.api.listarProvincias(),
      () => (this.provincias$ = undefined),
    ));
  }

  private recordar<T>(peticion: Observable<T>, olvidar: () => void): Observable<T> {
    return peticion.pipe(
      // Un fallo no se guarda: al reintentar se vuelve a pedir
      catchError((error) => {
        olvidar();
        return throwError(() => error);
      }),
      shareReplay(1),
    );
  }
}
