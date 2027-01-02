import { Component, inject, Injector, OnInit, signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { FieldTree, form } from '@angular/forms/signals';
import { Campo, leerEsquema, Modelo, modeloInicial } from './esquema';
import esquemas from './esquemas.fixture.json';
import { Formulario } from './formulario';
import { reglasDelFormulario } from './reglas';

let esquema: object = esquemas.SOLICITUD;
let exigir = true;

@Component({
  selector: 'app-anfitrion',
  imports: [Formulario],
  template: `<app-formulario [campos]="campos" [arbol]="arbol" />`,
})
class Anfitrion implements OnInit {
  private readonly injector = inject(Injector);
  campos: Campo[] = leerEsquema(esquema);
  modelo = signal<Modelo>(modeloInicial(this.campos));
  arbol!: FieldTree<Modelo>;

  constructor() {
    this.arbol = form(
      this.modelo,
      (ruta) => reglasDelFormulario(ruta, this.campos, { exigirObligatorios: exigir }),
      { injector: this.injector },
    );
  }

  ngOnInit(): void {
    this.arbol().markAsTouched();
  }
}

describe('Formulario', () => {
  async function montar(con: object, opciones: { exigir?: boolean } = {}) {
    esquema = con;
    exigir = opciones.exigir ?? true;
    const fixture = TestBed.createComponent(Anfitrion);
    await fixture.whenStable();
    const c = fixture.componentInstance;
    const el: HTMLElement = fixture.nativeElement;
    const poner = async (valores: Modelo) => {
      c.modelo.update((m) => ({ ...m, ...valores }));
      await fixture.whenStable();
    };
    const etiquetas = () =>
      [...el.querySelectorAll('label')].map((l) => l.textContent!.replace(/\s+/g, ' ').trim());
    const fallo = (nombre: string) =>
      el.querySelector(`#datos-${nombre}`)?.closest('.campo')?.querySelector('mat-error')
        ?.textContent ?? '';
    return { fixture, c, el, poner, etiquetas, fallo };
  }

  it('pinta cada campo con su etiqueta y su control, en orden', async () => {
    const { el, etiquetas } = await montar(esquemas.VALORACION);

    expect(etiquetas()).toEqual(['Puntuación', 'Informe', 'Propuesta']);
    expect(el.querySelector('#datos-puntuacion')!.getAttribute('inputmode')).toBe('numeric');
    expect(el.querySelector('textarea#datos-informe')).not.toBeNull();
    expect(el.querySelector('select#datos-propuesta')!.textContent).toContain('Desfavorable');
  });

  it('el importe concedido depende del sentido', async () => {
    const { c, el, poner, fallo } = await montar(esquemas.RESOLUCION);
    const resto = { fecha: '2027-01-02', motivacion: 'Bien' };

    await poner({ ...resto, sentido: 'CONCEDIDA' });
    expect(fallo('importeConcedido')).toContain('Falta este dato');
    expect(c.arbol().valid()).toBe(false);

    await poner({ sentido: 'DENEGADA' });
    expect(el.querySelector('#datos-importeConcedido')).toBeNull();
    expect(c.arbol().valid()).toBe(true);
  });

  it('un texto en blanco no cuenta como relleno', async () => {
    const { poner, fallo } = await montar(esquemas.SOLICITUD);

    await poner({ titulo: '   ' });

    expect(fallo('titulo')).toContain('Falta este dato');
  });

  it('un borrador admite lo que falta, pero no lo que está mal', async () => {
    const { c, poner, fallo } = await montar(esquemas.VALORACION, { exigir: false });
    expect(c.arbol().valid()).toBe(true);

    await poner({ puntuacion: '101' });

    expect(fallo('puntuacion')).toContain('Escribe un número entero entre 0 y 100');
    expect(c.arbol().valid()).toBe(false);
  });

  it('explica cómo escribir un importe', async () => {
    const { poner, fallo } = await montar(esquemas.SOLICITUD);

    await poner({ presupuestoTotal: '1234.5' });
    expect(fallo('presupuestoTotal')).toContain('Usa la coma para los decimales');
    await poner({ presupuestoTotal: '0' });
    expect(fallo('presupuestoTotal')).toContain('Escribe un importe mayor que cero');
    await poner({ presupuestoTotal: '1.234,5' });
    expect(fallo('presupuestoTotal')).toBe('');
  });

  it('cuenta los caracteres sin recortar lo pegado', async () => {
    const { el, poner, fallo } = await montar(esquemas.SOLICITUD);

    await poner({ titulo: '😀'.repeat(201) });

    expect(el.textContent).toContain('201 de 200');
    expect(fallo('titulo')).toContain('Acorta el texto hasta 200 caracteres');
    expect(el.querySelector('#datos-titulo')!.hasAttribute('maxlength')).toBe(false);
  });

  it('no admite una fecha con un año imposible', async () => {
    const { poner, fallo } = await montar(esquemas.SOLICITUD);

    await poner({ fechaInicioPrevista: '0202-03-01' });

    expect(fallo('fechaInicioPrevista')).toContain('La fecha no es válida');
  });
});
