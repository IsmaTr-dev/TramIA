import { DatePipe } from '@angular/common';
import {
  afterRenderEffect,
  Component,
  computed,
  ElementRef,
  inject,
  linkedSignal,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { form, FormField } from '@angular/forms/signals';
import { MatButtonModule } from '@angular/material/button';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSelectModule } from '@angular/material/select';
import { ActivatedRoute, Params, Router, RouterLink } from '@angular/router';
import {
  BehaviorSubject,
  catchError,
  combineLatest,
  forkJoin,
  map,
  of,
  switchMap,
  tap,
} from 'rxjs';
import { DefinicionFase, ExpedientesService, PaginaExpedientes } from '../../api';
import { CAMPOS_CON_BORDE } from '../../comun/campos';
import { Catalogo } from '../../comun/catalogo';
import { leerError } from '../../comun/errores';
import { Titulo } from '../../comun/titulo';
import { MemoriaBuscador } from '../memoria';
import { Consulta, Filtros, leerConsulta, parametrosDe, SIN_FILTROS, TAMANOS } from './consulta';

interface Resultado extends Consulta {
  pagina: PaginaExpedientes;
  fases: DefinicionFase[];
}

@Component({
  selector: 'app-buscador',
  providers: [CAMPOS_CON_BORDE],
  imports: [
    DatePipe,
    FormField,
    MatButtonModule,
    MatInputModule,
    MatProgressBarModule,
    MatSelectModule,
    RouterLink,
    Titulo,
  ],
  templateUrl: './buscador.html',
  styleUrl: './buscador.scss',
})
export class Buscador {
  private readonly api = inject(ExpedientesService);
  private readonly catalogo = inject(Catalogo);
  private readonly memoria = inject(MemoriaBuscador);
  private readonly router = inject(Router);
  private readonly ruta = inject(ActivatedRoute);
  private readonly elemento = inject<ElementRef<HTMLElement>>(ElementRef);

  protected readonly tamanos = TAMANOS;
  protected readonly modelo = signal<Filtros>(SIN_FILTROS);
  protected readonly f = form(this.modelo);

  protected readonly cargando = signal(true);
  protected readonly error = signal<string | null>(null);
  protected readonly resultado = signal<Resultado | null>(null);
  /** El alta que acaba de traer aquí. Se avisa una vez. */
  protected readonly creado = signal(this.memoria.creado);
  /** Se conservan mientras llega la siguiente respuesta, para no vaciar el selector. */
  protected readonly fases = linkedSignal<Resultado | null, DefinicionFase[]>({
    source: this.resultado,
    computation: (resultado, anterior) => resultado?.fases ?? anterior?.value ?? [],
  });

  protected readonly filas = computed(() => {
    const resultado = this.resultado();
    return (resultado?.pagina.contenido ?? []).map((expediente) => {
      const posicion = resultado!.fases.findIndex((fase) => fase.codigo === expediente.fase);
      return {
        ...expediente,
        nombreFase: resultado!.fases[posicion]?.nombre ?? expediente.fase,
        pasos: resultado!.fases.map((_, i) => i <= posicion),
      };
    });
  });
  protected readonly hayFiltros = computed(() =>
    Object.values(this.resultado()?.filtros ?? SIN_FILTROS).some(Boolean),
  );
  protected readonly rango = computed(() => {
    const { page, size, pagina } = this.resultado()!;
    const primero = page * size + 1;
    return `${primero}–${primero + pagina.contenido.length - 1} de ${pagina.total}`;
  });

  private readonly recargar$ = new BehaviorSubject<void>(undefined);

  constructor() {
    this.memoria.creado = null;

    combineLatest([this.ruta.queryParams, this.recargar$])
      .pipe(
        map(([parametros]) => ({ parametros, consulta: leerConsulta(parametros) })),
        tap(({ parametros, consulta }) => {
          this.memoria.parametros = parametros;
          this.modelo.set(consulta.filtros);
          this.cargando.set(true);
          this.error.set(null);
        }),
        // Una respuesta que llega tarde se cancela
        switchMap(({ consulta }) => this.preguntar(consulta)),
        takeUntilDestroyed(),
      )
      .subscribe((resultado) => {
        this.cargando.set(false);
        this.resultado.set(resultado);
        this.noPasarDelFinal(resultado);
      });

    afterRenderEffect(() => {
      const abierto = this.memoria.abierto;
      if (this.resultado() && abierto) {
        this.memoria.abierto = null;
        this.elemento.nativeElement.querySelector<HTMLElement>(`[data-id="${abierto}"]`)?.focus();
      }
    });
  }

  protected buscar(evento: Event): void {
    evento.preventDefault();
    this.creado.set(null);
    this.navegar({ filtros: this.modelo(), page: 0, size: this.tamanoActual() });
  }

  protected quitarFiltros(): void {
    this.creado.set(null);
    this.modelo.set(SIN_FILTROS);
    this.navegar({ filtros: SIN_FILTROS, page: 0, size: this.tamanoActual() });
  }

  protected irA(page: number): void {
    const resultado = this.resultado();
    if (resultado && page >= 0 && page * resultado.size < resultado.pagina.total) {
      this.navegar({ filtros: resultado.filtros, page, size: resultado.size });
    }
  }

  protected cambiarTamano(size: number): void {
    this.navegar({ filtros: this.resultado()!.filtros, page: 0, size });
  }

  protected reintentar(): void {
    this.recargar$.next();
  }

  protected abrir(id: string): void {
    this.memoria.abierto = id;
  }

  private tamanoActual(): number {
    return leerConsulta(this.ruta.snapshot.queryParams).size;
  }

  private preguntar(consulta: Consulta) {
    const { numero, nif, nombre, fase } = consulta.filtros;
    return forkJoin({
      procedimiento: this.catalogo.procedimiento(),
      pagina: this.api.buscarExpedientes(
        numero || undefined,
        nif || undefined,
        nombre || undefined,
        fase || undefined,
        consulta.page,
        consulta.size,
      ),
    }).pipe(
      map(({ procedimiento, pagina }) => ({ ...consulta, pagina, fases: procedimiento.fases })),
      catchError((error) => {
        this.error.set(leerError(error).mensaje);
        return of(null);
      }),
    );
  }

  /** Una URL guardada puede pedir una página que ya no existe. */
  private noPasarDelFinal(resultado: Resultado | null): void {
    if (resultado && resultado.page > 0 && !resultado.pagina.contenido.length) {
      const ultima = Math.max(0, Math.ceil(resultado.pagina.total / resultado.size) - 1);
      this.navegar({ ...resultado, page: ultima }, true);
    }
  }

  private navegar(consulta: Consulta, reemplazar = false): void {
    const queryParams: Params = parametrosDe(consulta);
    const destino = this.router.createUrlTree([], { relativeTo: this.ruta, queryParams });
    // El router no navega a donde ya está, y quien pulsa Buscar espera una respuesta
    if (this.router.serializeUrl(destino) === this.router.url) {
      this.recargar$.next();
    } else {
      void this.router.navigateByUrl(destino, { replaceUrl: reemplazar });
    }
  }
}
