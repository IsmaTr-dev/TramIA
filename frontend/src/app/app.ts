import { Component } from '@angular/core';
import { RouterLink, RouterOutlet } from '@angular/router';

@Component({
  imports: [RouterLink, RouterOutlet],
  selector: 'app-root',
  templateUrl: './app.html',
  styleUrl: './app.scss',
})
export class App {
  /** Con la base en "/", un enlace a "#contenido" recargaría la portada. */
  protected saltar(evento: Event, contenido: HTMLElement): void {
    evento.preventDefault();
    contenido.focus();
  }
}
