import {
  afterRenderEffect,
  Component,
  input,
  linkedSignal,
  model,
  output,
  viewChild,
} from '@angular/core';
import { FormValueControl, ValidationError } from '@angular/forms/signals';
import { DateAdapter, MAT_DATE_FORMATS, MAT_DATE_LOCALE } from '@angular/material/core';
import { MatDatepickerIntl, MatDatepickerModule } from '@angular/material/datepicker';
import { MatInput, MatInputModule } from '@angular/material/input';
import { MensajePipe } from '../comun/mensaje';
import {
  AdaptadorFecha,
  aIso,
  deIso,
  FORMATOS_DE_FECHA,
  leerFecha,
  TextosDelCalendario,
} from './fecha';

/**
 * Fecha tecleada o elegida en un calendario. El valor es «aaaa-mm-dd»; mientras lo escrito no sea
 * una fecha, el valor es el propio texto, y la validación lo rechaza.
 */
@Component({
  selector: 'app-campo-fecha',
  imports: [MatDatepickerModule, MatInputModule, MensajePipe],
  providers: [
    { provide: DateAdapter, useClass: AdaptadorFecha },
    { provide: MAT_DATE_LOCALE, useValue: 'es-ES' },
    { provide: MAT_DATE_FORMATS, useValue: FORMATOS_DE_FECHA },
    { provide: MatDatepickerIntl, useClass: TextosDelCalendario },
  ],
  template: `
    <mat-form-field>
      <input
        matInput
        #entrada="matInput"
        placeholder="dd/mm/aaaa"
        autocomplete="off"
        [id]="idControl()"
        [required]="required()"
        [matDatepicker]="calendario"
        [value]="elegida()"
        [errorStateMatcher]="marcado"
        (input)="escrito($event)"
        (dateChange)="escogida($event.value)"
        (blur)="touch.emit()"
      />
      <mat-datepicker-toggle matIconSuffix [for]="calendario" />
      <mat-datepicker #calendario />
      <mat-error>{{ errors() | mensaje }}</mat-error>
    </mat-form-field>
  `,
})
export class CampoFecha implements FormValueControl<string> {
  readonly value = model('');
  readonly errors = input<readonly ValidationError.WithOptionalFieldTree[]>([]);
  readonly invalid = input(false);
  readonly touched = input(false);
  readonly required = input(false);
  readonly touch = output<void>();
  readonly idControl = input.required<string>();

  private readonly entrada = viewChild(MatInput);

  /** Lo que ve el calendario. No cambia mientras se escribe algo a medias, o borraría el texto. */
  protected readonly elegida = linkedSignal<string, Date | null>({
    source: this.value,
    computation: (valor, previo) => deIso(valor) ?? (valor ? (previo?.value ?? null) : null),
  });

  // No hay NgControl del que Material saque el estado de error
  protected readonly marcado = { isErrorState: () => this.invalid() && this.touched() };

  constructor() {
    // Después de pintar: antes, el input aún no tiene el criterio de error
    afterRenderEffect(() => {
      this.invalid();
      this.touched();
      this.entrada()?.updateErrorState();
    });
  }

  protected escrito(evento: Event): void {
    const texto = (evento.target as HTMLInputElement).value.trim();
    const fecha = leerFecha(texto);
    this.value.set(fecha ? aIso(fecha) : texto);
  }

  protected escogida(fecha: Date | null): void {
    // Con texto a medias llega null: ya lo ha recogido «escrito»
    if (fecha) {
      this.value.set(aIso(fecha));
    }
  }
}
