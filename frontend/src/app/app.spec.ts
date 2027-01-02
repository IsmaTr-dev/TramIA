import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { App } from './app';

describe('App', () => {
  it('lleva la marca, que vuelve al buscador, y ningún menú', async () => {
    TestBed.configureTestingModule({ providers: [provideRouter([])] });
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    const cabecera = (fixture.nativeElement as HTMLElement).querySelector('header')!;

    expect(cabecera.textContent).toContain('Tramitación de expedientes asistida con IA');
    const enlaces = cabecera.querySelectorAll('a');
    expect(enlaces.length).toBe(1);
    expect(enlaces[0].getAttribute('href')).toBe('/expedientes');
    expect(cabecera.querySelector('nav')).toBeNull();
  });
});
