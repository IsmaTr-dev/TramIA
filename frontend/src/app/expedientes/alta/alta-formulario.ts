import {
  afterNextRender,
  Component,
  DestroyRef,
  ElementRef,
  inject,
  Injector,
  input,
  OnInit,
  signal,
  WritableSignal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FieldTree, form, FormField, submit, validate } from '@angular/forms/signals';
import { MatButtonModule } from '@angular/material/button';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { Router, RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { DefinicionProcedimiento, ExpedientesService, ProvinciaCatalogo } from '../../api';
import { ErrorApi, leerError } from '../../comun/errores';
import { MensajePipe } from '../../comun/mensaje';
import {
  Campo,
  leerEsquema,
  leerImporte,
  Modelo,
  modeloInicial,
  valoresDe,
} from '../../formulario/esquema';
import { Formulario } from '../../formulario/formulario';
import { reglasDelFormulario } from '../../formulario/reglas';
import { MemoriaBuscador } from '../memoria';
import { Hueco, huecosDe, motivoDeRechazo } from './documentos';
import {
  aDatosInteresado,
  CAMPOS_INTERESADO,
  Interesado,
  reglasDelInteresado,
  SIN_INTERESADO,
} from './interesado';

interface Datos {
  interesado: Interesado;
  datos: Modelo;
}

interface Aviso {
  texto: string;
  /** El control al que lleva. Los avisos generales no llevan a ninguno. */
  id?: string;
}

interface ErrorDeCampo {
  kind: string;
  message: string;
  fieldTree: FieldTree<string>;
}

@Component({
  selector: 'app-alta-formulario',
  imports: [
    Formulario,
    FormField,
    MatButtonModule,
    MatInputModule,
    MatSelectModule,
    MensajePipe,
    RouterLink,
  ],
  templateUrl: './alta-formulario.html',
  styleUrl: './alta-formulario.scss',
  host: { '(window:beforeunload)': 'alRecargar($event)' },
})
export class AltaFormulario implements OnInit {
  readonly procedimiento = input.required<DefinicionProcedimiento>();
  readonly provincias = input.required<ProvinciaCatalogo[]>();

  private readonly api = inject(ExpedientesService);
  private readonly router = inject(Router);
  private readonly memoria = inject(MemoriaBuscador);
  private readonly injector = inject(Injector);
  private readonly destruido = inject(DestroyRef);
  private readonly elemento = inject<ElementRef<HTMLElement>>(ElementRef);

  protected readonly camposInteresado = CAMPOS_INTERESADO;
  protected readonly sexos = [
    { valor: 'HOMBRE', etiqueta: 'Hombre' },
    { valor: 'MUJER', etiqueta: 'Mujer' },
  ];
  protected campos: Campo[] = [];
  protected huecos: Hueco[] = [];
  /** No se sabe pintar el formulario: mejor decirlo que dejarse un campo. */
  protected noSePuede: string | null = null;

  protected readonly modelo: WritableSignal<Datos> = signal({
    interesado: SIN_INTERESADO,
    datos: {},
  });
  protected f!: FieldTree<Datos>;
  protected readonly ficheros = signal<Record<string, File | undefined>>({});
  protected readonly fallos = signal<Record<string, string | undefined>>({});
  protected readonly resumen = signal<Aviso[]>([]);
  /** El NIF con el que buscar el alta que ya se había registrado. */
  protected readonly registrada = signal<string | null>(null);
  protected readonly enviando = signal(false);
  protected readonly preguntando = signal(false);

  /** La misma en todos los reintentos: así un alta no se duplica. */
  private readonly clave = crypto.randomUUID();
  private responder?: (salir: boolean) => void;
  private terminado = false;

  ngOnInit(): void {
    const inicial = [...this.procedimiento().fases].sort((a, b) => a.orden - b.orden)[0];
    try {
      this.campos = leerEsquema(inicial.formulario ?? {});
    } catch (error) {
      this.noSePuede = (error as Error).message;
    }
    this.huecos = huecosDe(this.procedimiento(), inicial.codigo);
    this.modelo.set({ interesado: SIN_INTERESADO, datos: modeloInicial(this.campos) });
    this.f = form(
      this.modelo,
      (ruta) => {
        reglasDelInteresado(ruta.interesado, this.provincias());
        reglasDelFormulario(ruta.datos, this.campos, { exigirObligatorios: true });
        // Cruza dos campos, y eso no lo puede decir JSON Schema
        const { importeSolicitado, presupuestoTotal } = ruta.datos;
        if (this.campos.some((c) => c.nombre === 'importeSolicitado')) {
          validate(importeSolicitado, ({ value, valueOf }) => {
            const pedido = leerImporte(value());
            const total = leerImporte(valueOf(presupuestoTotal));
            return pedido !== null && total !== null && pedido > total
              ? { kind: 'importes', message: 'No puede superar el presupuesto total' }
              : undefined;
          });
        }
      },
      { injector: this.injector },
    );
  }

  protected delInteresado(nombre: keyof Interesado): FieldTree<string> {
    return this.f.interesado[nombre];
  }

  protected async elegir(hueco: Hueco, evento: Event): Promise<void> {
    const fichero = (evento.target as HTMLInputElement).files?.[0];
    this.ficheros.update((f) => ({ ...f, [hueco.tipo]: fichero }));
    const motivo = fichero ? await motivoDeRechazo(fichero) : null;
    this.fallos.update((f) => ({ ...f, [hueco.tipo]: motivo ?? undefined }));
  }

  protected async enviar(evento: Event): Promise<void> {
    evento.preventDefault();
    if (this.enviando()) return;
    this.enviando.set(true);
    this.registrada.set(null);
    this.resumen.set([]);

    const documentosBien = await this.comprobarDocumentos();
    let enviado = false;
    await submit(this.f, async () => {
      if (!documentosBien) return undefined;
      enviado = true;
      return this.crear();
    });
    if (!enviado) {
      this.mostrar(this.avisosDeLosCampos());
    }
    this.enviando.set(false);
  }

  /** Si hay datos, la guarda de la ruta pregunta antes. */
  protected cancelar(): void {
    void this.router.navigate(['/expedientes'], { queryParams: this.memoria.parametros });
  }

  protected irA(id: string, evento: Event): void {
    evento.preventDefault();
    this.elemento.nativeElement.querySelector<HTMLElement>('#' + id)?.focus();
  }

  puedeSalir(): boolean | Promise<boolean> {
    if (this.terminado || (!this.hayAlgo() && !this.enviando())) return true;
    this.responder?.(false);
    this.preguntando.set(true);
    this.enfocar('.descartar button');
    return new Promise((resolver) => (this.responder = resolver));
  }

  protected contestar(salir: boolean): void {
    this.preguntando.set(false);
    this.responder?.(salir);
    this.responder = undefined;
  }

  protected alRecargar(evento: BeforeUnloadEvent): void {
    if (!this.terminado && (this.hayAlgo() || this.enviando())) {
      evento.preventDefault();
    }
  }

  private hayAlgo(): boolean {
    const { interesado, datos } = this.modelo();
    return (
      [...Object.values(interesado), ...Object.values(datos)].some(Boolean) ||
      Object.values(this.ficheros()).some(Boolean)
    );
  }

  private async comprobarDocumentos(): Promise<boolean> {
    const fallos: Record<string, string> = {};
    for (const { tipo, nombre, obligatorio } of this.huecos) {
      const fichero = this.ficheros()[tipo];
      const motivo = fichero
        ? await motivoDeRechazo(fichero)
        : obligatorio
          ? `Adjunta el documento «${nombre}»`
          : null;
      if (motivo) fallos[tipo] = motivo;
    }
    this.fallos.set(fallos);
    return !Object.keys(fallos).length;
  }

  private async crear(): Promise<ErrorDeCampo[] | undefined> {
    const { interesado, datos } = this.modelo();
    const adjuntos = this.huecos.filter((hueco) => this.ficheros()[hueco.tipo]);
    try {
      const creado = await firstValueFrom(
        this.api
          .crearExpediente(
            this.clave,
            {
              procedimiento: this.procedimiento().codigo,
              interesado: aDatosInteresado(interesado),
              datos: valoresDe(this.campos, datos),
              documentos: adjuntos.map(({ tipo }) => ({ tipo })),
            },
            adjuntos.map(({ tipo }) => this.ficheros()[tipo]!),
          )
          // Si se abandona la pantalla, la respuesta ya no le importa a nadie
          .pipe(takeUntilDestroyed(this.destruido)),
        { defaultValue: null },
      );
      if (creado) {
        this.terminado = true;
        this.memoria.creado = creado.numero;
        await this.router.navigate(['/expedientes'], {
          queryParams: { numero: creado.numero },
          // Volver atrás no lleva a un formulario ya enviado
          replaceUrl: true,
        });
      }
      return undefined;
    } catch (error) {
      return this.explicar(leerError(error));
    }
  }

  /** Reparte lo que dice el servidor: cada cosa en su sitio y lo demás en el resumen. */
  private explicar(error: ErrorApi): ErrorDeCampo[] {
    if (error.codigo === 'CLAVE_REUTILIZADA') {
      this.terminado = true;
      this.registrada.set(aDatosInteresado(this.modelo().interesado).nif);
      this.mostrar([{ texto: 'Este alta ya se había registrado en un envío anterior.' }]);
      return [];
    }

    const deCampos: ErrorDeCampo[] = [];
    const avisos: Aviso[] = [];
    for (const { campo, motivo } of error.campos) {
      const destino = this.controlDe(campo);
      if (destino) {
        deCampos.push({ kind: 'servidor', message: motivo, fieldTree: destino.arbol });
        avisos.push({ texto: `${destino.etiqueta}: ${motivo}`, id: destino.id });
      } else {
        avisos.push({ texto: `${campo}: ${motivo}` });
      }
    }
    for (const tipo of error.documentos) {
      const hueco = this.huecos.find((h) => h.tipo === tipo);
      const motivo =
        error.codigo === 'DOCUMENTO_NO_PERMITIDO' ? 'No se admite' : 'Falta este documento';
      if (hueco) {
        this.fallos.update((f) => ({ ...f, [tipo]: motivo }));
      }
      avisos.push({
        texto: `${hueco?.nombre ?? tipo}: ${motivo.toLowerCase()}`,
        id: hueco && `doc-${tipo}`,
      });
    }
    if (!avisos.length) {
      const sinServicio = error.mensaje === 'No se puede contactar con el servicio.';
      avisos.push({
        texto: sinServicio ? `${error.mensaje} Reintentar no duplica el alta.` : error.mensaje,
      });
    }
    this.mostrar(avisos);
    return deCampos;
  }

  /** De «interesado.nif» o «datos.titulo» al control que lo pinta, si lo hay. */
  private controlDe(campo: string) {
    const [seccion, nombre] = campo.split('.');
    if (seccion === 'interesado') {
      const definicion = CAMPOS_INTERESADO.find((c) => c.nombre === nombre);
      return (
        definicion && {
          etiqueta: definicion.etiqueta,
          id: definicion.nombre,
          arbol: this.delInteresado(definicion.nombre),
        }
      );
    }
    const definicion = seccion === 'datos' && this.campos.find((c) => c.nombre === nombre);
    if (!definicion) return undefined;
    const arbol = (this.f.datos as unknown as Record<string, FieldTree<string>>)[nombre];
    return arbol().hidden()
      ? undefined
      : { etiqueta: definicion.etiqueta, id: `datos-${nombre}`, arbol };
  }

  /** Lo que está mal antes de enviar, en el orden en que se ve. */
  private avisosDeLosCampos(): Aviso[] {
    const nombres = [
      ...CAMPOS_INTERESADO.map((c) => `interesado.${c.nombre}`),
      ...this.campos.map((c) => `datos.${c.nombre}`),
    ];
    const avisos: Aviso[] = [];
    for (const nombre of nombres) {
      const control = this.controlDe(nombre);
      const mensaje = control?.arbol().errors()[0]?.message;
      if (control && mensaje) {
        avisos.push({ texto: conEtiqueta(control.etiqueta, mensaje), id: control.id });
      }
    }
    for (const { tipo, nombre } of this.huecos) {
      const mensaje = this.fallos()[tipo];
      if (mensaje) {
        avisos.push({ texto: conEtiqueta(nombre, mensaje), id: `doc-${tipo}` });
      }
    }
    return avisos;
  }

  private mostrar(avisos: Aviso[]): void {
    this.resumen.set(avisos);
    this.enfocar('.resumen');
  }

  private enfocar(selector: string): void {
    afterNextRender(
      () => this.elemento.nativeElement.querySelector<HTMLElement>(selector)?.focus(),
      { injector: this.injector },
    );
  }
}

/** «Indica el nombre» se entiende solo; «Es demasiado largo» necesita saber de qué campo. */
function conEtiqueta(etiqueta: string, mensaje: string): string {
  return /^(Indica|Adjunta)/.test(mensaje)
    ? mensaje
    : `${etiqueta}: ${mensaje.charAt(0).toLowerCase()}${mensaje.slice(1)}`;
}
