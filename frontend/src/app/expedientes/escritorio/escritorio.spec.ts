import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { MemoriaBuscador } from '../memoria';
import { Escritorio } from './escritorio';

describe('Escritorio', () => {
  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideRouter([{ path: 'expedientes/:id', component: Escritorio }])],
    });
  });

  it('de momento solo dice TBA, y vuelve a la búsqueda que se tenía', async () => {
    TestBed.inject(MemoriaBuscador).parametros = { fase: 'CIERRE', page: '1' };
    const harness = await RouterTestingHarness.create('/expedientes/abc');
    const pantalla = harness.routeNativeElement!;

    expect(pantalla.querySelector('h1')!.textContent).toContain('Escritorio de tramitación');
    expect(pantalla.textContent).toContain('TBA');
    expect(pantalla.querySelector('a')!.getAttribute('href')).toBe(
      '/expedientes?fase=CIERRE&page=1',
    );
  });
});
