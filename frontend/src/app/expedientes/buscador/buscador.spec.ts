import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { registerLocaleData } from '@angular/common';
import localeEs from '@angular/common/locales/es';
import { LOCALE_ID } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { provideApi } from '../../api';
import { abrirLista, elegir } from '../../pruebas';
import { MemoriaBuscador } from '../memoria';
import { Buscador } from './buscador';

registerLocaleData(localeEs);

const PROCEDIMIENTO = {
  codigo: 'SUB',
  fases: [
    { codigo: 'SOLICITUD', nombre: 'Solicitud', orden: 1 },
    { codigo: 'VALORACION', nombre: 'Valoración', orden: 2 },
    { codigo: 'RESOLUCION', nombre: 'Resolución', orden: 3 },
    { codigo: 'CIERRE', nombre: 'Cierre', orden: 4 },
  ],
};

const expediente = (n: number) => ({
  id: 'id-' + n,
  numero: 'SUB-2027-00000' + n,
  nif: '12345678Z',
  nombre: 'Ana',
  apellidos: 'Muñoz',
  fase: 'VALORACION',
  creadoEn: '2027-01-02T10:00:00Z',
});

describe('Buscador', () => {
  let http: HttpTestingController;
  let harness: RouterTestingHarness;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([
          { path: 'expedientes', component: Buscador },
          { path: 'expedientes/:id', children: [] },
        ]),
        provideHttpClient(),
        provideHttpClientTesting(),
        provideApi('/api'),
        { provide: LOCALE_ID, useValue: 'es-ES' },
      ],
    });
    http = TestBed.inject(HttpTestingController);
  });

  const pantalla = () => harness.routeNativeElement!;
  const texto = () => pantalla().textContent!.replace(/\s+/g, ' ');
  const estable = () => harness.fixture.whenStable();
  const url = () => TestBed.inject(Router).url;

  async function abrir(ruta: string) {
    harness = await RouterTestingHarness.create(ruta);
    http.match('/api/procedimientos/SUB').forEach((r) => r.flush(PROCEDIMIENTO));
    await estable();
  }

  const peticion = () => http.expectOne((r) => r.url === '/api/expedientes');

  async function responder(contenido: unknown[], total = contenido.length) {
    const r = peticion();
    r.flush({ contenido, page: 0, size: 20, total });
    await estable();
    return r.request;
  }

  async function escribir(id: string, valor: string) {
    const campo = pantalla().querySelector<HTMLInputElement>('#' + id)!;
    campo.value = valor;
    campo.dispatchEvent(new Event('input'));
    await estable();
  }

  const pulsar = async (etiqueta: string) => {
    [...pantalla().querySelectorAll('button')]
      .find((b) => b.textContent!.trim() === etiqueta)!
      .click();
    await estable();
  };

  it('busca con los filtros de la URL y los enseña en los campos', async () => {
    await abrir('/expedientes?nombre=ana&fase=CIERRE&page=1&size=50');

    const pedida = await responder([expediente(1)], 51);

    expect(pedida.params.get('nombre')).toBe('ana');
    expect(pedida.params.get('fase')).toBe('CIERRE');
    expect(pedida.params.get('page')).toBe('1');
    expect(pedida.params.get('size')).toBe('50');
    expect(pedida.params.has('numero')).toBe(false);
    expect(pantalla().querySelector<HTMLInputElement>('#nombre')!.value).toBe('ana');
    expect(pantalla().querySelector('#fase')!.textContent).toContain('Cierre');
    expect(texto()).toContain('51–51 de 51');
  });

  it('un parámetro de URL imposible usa el valor por defecto', async () => {
    await abrir('/expedientes?page=abc&size=500');

    const pedida = await responder([]);

    expect(pedida.params.get('page')).toBe('0');
    expect(pedida.params.get('size')).toBe('15');
  });

  it('enseña 15 expedientes por página y deja pedir 30, 50 o 100', async () => {
    await abrir('/expedientes?size=20');
    const pedida = await responder([expediente(1)], 200);
    expect(pedida.params.get('size')).toBe('15');

    const opciones = await abrirLista(pantalla().querySelector('#tamano')!, estable);
    expect(opciones.map((o) => o.textContent!.trim())).toEqual(['15', '30', '50', '100']);
  });

  it('pinta cada expediente con su fase y un enlace en el número', async () => {
    await abrir('/expedientes');
    await responder([expediente(1)]);

    const enlace = pantalla().querySelector('tbody a')!;
    expect(enlace.textContent).toContain('SUB-2027-000001');
    expect(enlace.getAttribute('href')).toBe('/expedientes/id-1');
    expect(texto()).toContain('Muñoz, Ana');
    expect(texto()).toContain('Valoración');
    expect(texto()).toContain('02/01/2027');
    expect(texto()).toContain('1 expediente');
    expect(pantalla().querySelectorAll('tbody .pasos i.hecho').length).toBe(2);
  });

  it('distingue no tener expedientes de no encontrar ninguno', async () => {
    await abrir('/expedientes');
    await responder([]);
    expect(texto()).toContain('Todavía no hay expedientes');

    await escribir('nif', '00000000T');
    await pulsar('Buscar');
    await responder([]);
    expect(texto()).toContain('Ningún expediente cumple estos filtros');
    // El número vale a medias: no hay nada que pedir completo
    expect(texto()).not.toContain('completos');
  });

  it('si la búsqueda falla lo dice y deja reintentar', async () => {
    await abrir('/expedientes');
    peticion().flush('<html></html>', { status: 502, statusText: 'Bad Gateway' });
    await estable();
    expect(texto()).toContain('No se puede contactar con el servicio.');

    await pulsar('Reintentar');
    await responder([expediente(1)]);
    expect(texto()).toContain('SUB-2027-000001');
  });

  it('al buscar vuelve a la primera página y deja los filtros en la URL', async () => {
    await abrir('/expedientes?page=2&size=50');
    await responder([expediente(1)], 101);

    await escribir('nombre', 'muñoz ana');
    await pulsar('Buscar');

    expect(url()).toBe('/expedientes?nombre=mu%C3%B1oz%20ana&size=50');
    expect((await responder([])).params.get('page')).toBe('0');
  });

  it('la fase y el tamaño de página se eligen en desplegables de la aplicación', async () => {
    await abrir('/expedientes');
    await responder([expediente(1)], 30);
    expect(pantalla().querySelector('select')).toBeNull();

    await elegir(pantalla().querySelector('#tamano')!, '50', estable);
    expect(url()).toBe('/expedientes?size=50');
    await responder([expediente(1)], 30);

    await elegir(pantalla().querySelector('#fase')!, 'Valoración', estable);
    await pulsar('Buscar');
    expect(url()).toBe('/expedientes?fase=VALORACION&size=50');
    await responder([expediente(1)]);
  });

  it('buscar otra vez lo mismo vuelve a preguntar', async () => {
    await abrir('/expedientes');
    await responder([]);

    await pulsar('Buscar');

    await responder([expediente(1)]);
    expect(texto()).toContain('SUB-2027-000001');
  });

  it('una página más allá del final lleva a la última', async () => {
    await abrir('/expedientes?page=999');
    await responder([], 45);

    expect(url()).toBe('/expedientes?page=2');
    await responder([expediente(1)], 45);
  });

  it('descarta la respuesta de una búsqueda anterior', async () => {
    await abrir('/expedientes?nombre=uno');
    const vieja = peticion();

    await harness.navigateByUrl('/expedientes?nombre=dos');
    await estable();

    expect(vieja.cancelled).toBe(true);
    await responder([expediente(2)]);
    expect(texto()).toContain('SUB-2027-000002');
  });

  it('al volver de un expediente le devuelve el foco', async () => {
    const memoria = TestBed.inject(MemoriaBuscador);
    memoria.abierto = 'id-2';
    await abrir('/expedientes?fase=CIERRE');
    await responder([expediente(1), expediente(2)]);

    expect(document.activeElement?.textContent).toContain('SUB-2027-000002');
    expect(memoria.abierto).toBeNull();
    expect(memoria.parametros).toEqual({ fase: 'CIERRE' });
  });

  it('avisa del alta recién hecha y la resalta', async () => {
    TestBed.inject(MemoriaBuscador).creado = 'SUB-2027-000001';
    await abrir('/expedientes?numero=SUB-2027-000001');
    await responder([expediente(1)]);

    expect(pantalla().querySelector('.aviso')!.textContent).toContain(
      'Expediente SUB-2027-000001 creado.',
    );
    expect(pantalla().querySelector('tbody tr')!.classList).toContain('nuevo');
  });
});
