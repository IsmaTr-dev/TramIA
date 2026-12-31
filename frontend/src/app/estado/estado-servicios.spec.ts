import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { EstadoServicios } from './estado-servicios';

describe('EstadoServicios', () => {
  async function crear() {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    const fixture = TestBed.createComponent(EstadoServicios);
    await fixture.whenStable();
    const http = TestBed.inject(HttpTestingController);
    const texto = (servicio: string) =>
      (fixture.nativeElement as HTMLElement).querySelector(`[data-servicio="${servicio}"]`)
        ?.textContent;
    return { fixture, http, texto };
  }

  it('muestra que está comprobando mientras no hay respuesta', async () => {
    const { texto } = await crear();

    expect(texto('expedientes-service')).toContain('Comprobando');
    expect(texto('ia-service')).toContain('Comprobando');
  });

  it('muestra disponibles los servicios que responden UP', async () => {
    const { fixture, http, texto } = await crear();

    http.expectOne('/api/actuator/health').flush({ status: 'UP' });
    http.expectOne('/ia/health').flush({ status: 'UP' });
    await fixture.whenStable();

    expect(texto('expedientes-service')).toContain('Disponible');
    expect(texto('ia-service')).toContain('Disponible');
  });

  it('marca como no disponible solo el servicio que falla', async () => {
    const { fixture, http, texto } = await crear();

    http.expectOne('/api/actuator/health').flush({ status: 'UP' });
    http.expectOne('/ia/health').flush({ status: 'DOWN' }, { status: 503, statusText: 'Down' });
    await fixture.whenStable();

    expect(texto('expedientes-service')).toContain('Disponible');
    expect(texto('ia-service')).toContain('No disponible');
  });
});
