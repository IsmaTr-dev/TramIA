import { Component, input } from '@angular/core';
import { FieldTree, FormField } from '@angular/forms/signals';
import { MatInputModule } from '@angular/material/input';
import { MensajePipe } from '../comun/mensaje';
import { Campo, Modelo } from './esquema';
import { largo } from './reglas';

/** Pinta los campos de un formulario de fase dentro de la rejilla de quien lo usa. */
@Component({
  selector: 'app-formulario',
  imports: [FormField, MatInputModule, MensajePipe],
  templateUrl: './formulario.html',
  styleUrl: './formulario.scss',
})
export class Formulario {
  readonly campos = input.required<Campo[]>();
  /** Con las reglas de {@link reglasDelFormulario} ya aplicadas. */
  readonly arbol = input.required<FieldTree<Modelo>>();

  protected readonly largo = largo;

  protected de(nombre: string): FieldTree<string> {
    return (this.arbol() as unknown as Record<string, FieldTree<string>>)[nombre];
  }
}
