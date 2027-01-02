import { afterNextRender, Directive, ElementRef, inject } from '@angular/core';
import { Router } from '@angular/router';

/** El título de una pantalla recibe el foco al llegar a ella navegando, no al abrir la página. */
@Directive({
  selector: '[appTitulo]',
  host: { tabindex: '-1' },
})
export class Titulo {
  constructor() {
    const elemento = inject<ElementRef<HTMLElement>>(ElementRef);
    const navegando = !!inject(Router).currentNavigation()?.previousNavigation;
    afterNextRender(() => {
      if (navegando) {
        elemento.nativeElement.focus();
      }
    });
  }
}
