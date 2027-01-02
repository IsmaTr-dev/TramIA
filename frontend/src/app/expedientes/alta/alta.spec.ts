import { provideHttpClient } from '@angular/common/http';
import {
  HttpTestingController,
  provideHttpClientTesting,
  TestRequest,
} from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { provideApi } from '../../api';
import esquemas from '../../formulario/esquemas.fixture.json';
import { abrirLista, elegir } from '../../pruebas';
import { MemoriaBuscador } from '../memoria';
import { Alta } from './alta';
import { confirmarSalida } from './salida';

const PROCEDIMIENTO = {
  codigo: 'SUB',
  nombre: 'Subvención',
  fases: [
    {
      codigo: 'SOLICITUD',
      nombre: 'Solicitud',
      orden: 1,
      formulario: esquemas.SOLICITUD,
      documentosPermitidos: ['MEMORIA_PROYECTO', 'SOLICITUD_FIRMADA'],
    },
  ],
  transiciones: [
    { origen: 'SOLICITUD', destino: 'VALORACION', documentosRequeridos: ['SOLICITUD_FIRMADA'] },
  ],
  tiposDocumento: [
    { codigo: 'MEMORIA_PROYECTO', nombre: 'Memoria del proyecto' },
    { codigo: 'SOLICITUD_FIRMADA', nombre: 'Solicitud firmada' },
  ],
};
const PROVINCIAS = [
  { id: 'p-08', codigo: '08', nombre: 'Barcelona' },
  { id: 'p-41', codigo: '41', nombre: 'Sevilla' },
];
const COMPLETO = {
  nif: '12.345.678-z',
  nombre: 'Ana',
  apellidos: 'Muñoz',
  sexo: 'Mujer',
  email: 'ana@example.com',
  provinciaId: 'Sevilla',
  municipio: 'Sevilla',
  codigoPostal: '41001',
  calle: 'Sierpes',
  numero: '1',
  'datos-titulo': 'Proyecto',
  'datos-descripcion': 'Descripción',
  'datos-presupuestoTotal': '1.000',
  'datos-importeSolicitado': '500,50',
  'datos-fechaInicioPrevista': '01/03/2027',
};

const pdf = (nombre = 'solicitud año.pdf') => new File(['%PDF-1.7 x'], nombre);

describe('Alta', () => {
  let http: HttpTestingController;
  let harness: RouterTestingHarness;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([
          { path: 'expedientes/nuevo', component: Alta, canDeactivate: [confirmarSalida] },
          { path: 'expedientes', children: [] },
        ]),
        provideHttpClient(),
        provideHttpClientTesting(),
        provideApi('/api'),
      ],
    });
    http = TestBed.inject(HttpTestingController);
  });

  const pantalla = () => harness.routeNativeElement!;
  const texto = () => pantalla().textContent!.replace(/\s+/g, ' ');
  const estable = () => harness.fixture.whenStable();
  const url = () => TestBed.inject(Router).url;
  const control = (id: string) => pantalla().querySelector<HTMLInputElement>('#' + id)!;
  const enElCampo = (id: string) => control(id).closest('.campo')!.textContent!;

  async function abrir() {
    harness = await RouterTestingHarness.create('/expedientes/nuevo');
    http.expectOne('/api/procedimientos/SUB').flush(PROCEDIMIENTO);
    http.expectOne('/api/provincias').flush(PROVINCIAS);
    await estable();
  }

  async function escribir(valores: Record<string, string>) {
    for (const [id, valor] of Object.entries(valores)) {
      const campo = control(id);
      if (campo.tagName === 'MAT-SELECT') {
        await elegir(campo, valor, estable);
        continue;
      }
      campo.value = valor;
      campo.dispatchEvent(new Event('input'));
      campo.dispatchEvent(new Event('change'));
    }
    await estable();
  }

  async function adjuntar(tipo: string, fichero: File) {
    const campo = control('doc-' + tipo);
    Object.defineProperty(campo, 'files', { value: [fichero], configurable: true });
    campo.dispatchEvent(new Event('change'));
    await estable();
  }

  const boton = (etiqueta: string) =>
    [...pantalla().querySelectorAll('button')].find((b) => b.textContent!.trim() === etiqueta)!;

  async function pulsar(etiqueta: string) {
    boton(etiqueta).click();
    await estable();
  }

  /** Enviar lee la cabecera de los ficheros: la petición sale un poco después. */
  async function enviar(): Promise<TestRequest> {
    await pulsar('Crear expediente');
    let peticiones: TestRequest[] = [];
    await vi.waitFor(() => {
      peticiones = http.match('/api/expedientes');
      expect(peticiones.length).toBe(1);
    });
    return peticiones[0];
  }

  async function rellenar() {
    await escribir(COMPLETO);
    await adjuntar('SOLICITUD_FIRMADA', pdf());
  }

  /** El formulario atiende la respuesta un momento después de llegar. */
  async function atendida() {
    await vi.waitFor(() =>
      expect(boton('Crear expediente').getAttribute('aria-disabled')).not.toBe('true'),
    );
    await estable();
  }

  const rechazar = async (peticion: TestRequest, codigo: string, extra: object = {}) => {
    peticion.flush(
      { codigo, detail: 'Detalle del servicio', campos: [], documentos: [], ...extra },
      { status: 422, statusText: 'No' },
    );
    await atendida();
  };

  it('pide los catálogos y pinta el formulario, con lo obligatorio delante', async () => {
    await abrir();

    const etiquetas = [...pantalla().querySelectorAll('label')].map((l) =>
      l.textContent!.replace(/\s+/g, ' ').trim(),
    );
    expect(etiquetas.slice(6, 9)).toEqual(['Provincia *', 'Municipio *', 'Código postal *']);
    expect(etiquetas.slice(-2)).toEqual(['Solicitud firmada *', 'Memoria del proyecto (opcional)']);
    const provincias = await abrirLista(control('provinciaId'), estable);
    expect(provincias.map((o) => o.textContent!.trim())).toEqual(['Barcelona', 'Sevilla']);
    expect(pantalla().querySelector('h1')!.textContent).toContain('Nuevo expediente de subvención');
  });

  it('todo campo obligatorio lleva asterisco, y ningún opcional', async () => {
    await abrir();

    const sin = [...pantalla().querySelectorAll('label')]
      .filter((l) => !l.querySelector('.asterisco'))
      .map((l) => l.textContent!.replace(/\s+/g, ' ').trim());

    expect(sin).toEqual([
      'Teléfono (opcional)',
      'Piso (opc.)',
      'Letra (opc.)',
      'Memoria del proyecto (opcional)',
    ]);
    expect(texto()).toContain('Los campos marcados con * son obligatorios.');
    expect(control('doc-SOLICITUD_FIRMADA').getAttribute('aria-required')).toBe('true');
  });

  it('si no cargan los catálogos lo dice y deja reintentar', async () => {
    harness = await RouterTestingHarness.create('/expedientes/nuevo');
    http.expectOne('/api/procedimientos/SUB').flush('', { status: 502, statusText: 'No' });
    await estable();
    expect(texto()).toContain('No se puede contactar con el servicio.');

    await pulsar('Reintentar');
    http.expectOne('/api/procedimientos/SUB').flush(PROCEDIMIENTO);
    http.match('/api/provincias').forEach((r) => !r.cancelled && r.flush(PROVINCIAS));
    await estable();
    expect(control('nif')).not.toBeNull();
  });

  it('al enviar vacío resume lo que falta, le da el foco y no llama', async () => {
    await abrir();

    await pulsar('Crear expediente');
    await vi.waitFor(() => expect(texto()).toContain('Revisa 16 campos'));

    const resumen = pantalla().querySelector<HTMLElement>('.resumen')!;
    await vi.waitFor(() => expect(document.activeElement).toBe(resumen));
    expect(resumen.textContent).toContain('Indica el NIF o NIE');
    expect(resumen.textContent).toContain('Título del proyecto: falta este dato');
    http.expectNone('/api/expedientes');

    resumen.querySelector('a')!.click();
    expect(document.activeElement).toBe(control('nif'));
  });

  it('repite las reglas del servidor antes de enviar', async () => {
    await abrir();
    await escribir({
      nif: '12345678A',
      provinciaId: 'Barcelona',
      codigoPostal: '41001',
      email: 'ana@sinpunto',
      telefono: '12',
      'datos-presupuestoTotal': '100',
      'datos-importeSolicitado': '101',
    });

    await pulsar('Crear expediente');
    await vi.waitFor(() => expect(texto()).toContain('Revisa'));

    expect(enElCampo('nif')).toContain('la letra no son válidos');
    expect(enElCampo('codigoPostal')).toContain('No corresponde a la provincia');
    expect(enElCampo('email')).toContain('nombre@dominio.es');
    expect(enElCampo('telefono')).toContain('9 cifras');
    expect(enElCampo('datos-importeSolicitado')).toContain('No puede superar el presupuesto');
  });

  it('un fichero que no es PDF o pasa de 10 MB se dice en su hueco', async () => {
    await abrir();

    await adjuntar('SOLICITUD_FIRMADA', new File(['hola'], 'a.pdf'));
    await vi.waitFor(() =>
      expect(enElCampo('doc-SOLICITUD_FIRMADA')).toContain('Este fichero no es un PDF'),
    );

    const grande = new File(['%PDF-', new Uint8Array(10 * 1024 * 1024)], 'b.pdf');
    await adjuntar('MEMORIA_PROYECTO', grande);
    await vi.waitFor(() => expect(enElCampo('doc-MEMORIA_PROYECTO')).toContain('10 MB'));
  });

  it('los campos de fichero están en español y dicen cuál se ha elegido', async () => {
    await abrir();
    expect(enElCampo('doc-SOLICITUD_FIRMADA')).toContain('Elegir fichero');
    expect(enElCampo('doc-SOLICITUD_FIRMADA')).toContain('Ningún fichero elegido');

    await adjuntar('SOLICITUD_FIRMADA', pdf('mi solicitud.pdf'));

    expect(enElCampo('doc-SOLICITUD_FIRMADA')).toContain('mi solicitud.pdf');
    // El navegador pondría su propio aviso, en su idioma
    expect(control('doc-SOLICITUD_FIRMADA').title).toBe('mi solicitud.pdf');
  });

  it('envía los datos normalizados y los ficheros en el orden de sus tipos', async () => {
    await abrir();
    await rellenar();
    await adjuntar('MEMORIA_PROYECTO', pdf('memoria.pdf'));

    const peticion = await enviar();
    const cuerpo = peticion.request.body as FormData;
    const alta = JSON.parse(await (cuerpo.get('alta') as Blob).text());

    expect(peticion.request.headers.get('Idempotency-Key')).toMatch(/^[0-9a-f-]{36}$/);
    expect(alta.procedimiento).toBe('SUB');
    expect(alta.interesado.nif).toBe('12345678Z');
    expect(alta.interesado).not.toHaveProperty('telefono');
    expect(alta.datos).toMatchObject({
      presupuestoTotal: 1000,
      importeSolicitado: 500.5,
      fechaInicioPrevista: '2027-03-01',
    });
    expect(alta.documentos).toEqual([{ tipo: 'SOLICITUD_FIRMADA' }, { tipo: 'MEMORIA_PROYECTO' }]);
    expect(cuerpo.getAll('ficheros').map((f) => (f as File).name)).toEqual([
      'solicitud año.pdf',
      'memoria.pdf',
    ]);
    expect(boton('Crear expediente').getAttribute('aria-disabled')).toBe('true');

    peticion.flush({
      expedienteId: 'e1',
      numero: 'SUB-2027-000009',
      fase: 'SOLICITUD',
      version: 0,
    });
    await vi.waitFor(() => expect(url()).toBe('/expedientes?numero=SUB-2027-000009'));
    expect(TestBed.inject(MemoriaBuscador).creado).toBe('SUB-2027-000009');
  });

  it('un reintento lleva la misma clave', async () => {
    await abrir();
    await rellenar();

    const primera = await enviar();
    primera.flush('<html></html>', { status: 502, statusText: 'Bad Gateway' });
    await atendida();
    expect(texto()).toContain(
      'No se puede contactar con el servicio. Reintentar no duplica el alta.',
    );

    const segunda = await enviar();
    expect(segunda.request.headers.get('Idempotency-Key')).toBe(
      primera.request.headers.get('Idempotency-Key'),
    );
  });

  it('pone cada error del servidor en su campo, y el resto en el resumen', async () => {
    await abrir();
    await rellenar();

    await rechazar(await enviar(), 'REQUISITOS_PENDIENTES', {
      campos: [
        { campo: 'interesado.nif', motivo: 'no es válido' },
        { campo: 'datos.titulo', motivo: 'es obligatorio' },
        { campo: 'datos.otroCampo', motivo: 'sobra' },
      ],
      documentos: ['SOLICITUD_FIRMADA'],
    });

    expect(enElCampo('nif')).toContain('No es válido');
    expect(enElCampo('datos-titulo')).toContain('Es obligatorio');
    expect(enElCampo('doc-SOLICITUD_FIRMADA')).toContain('Falta este documento');
    const resumen = pantalla().querySelector('.resumen')!.textContent!;
    expect(resumen).toContain('datos.otroCampo: sobra');
    expect(resumen).toContain('NIF o NIE: no es válido');

    await escribir({ nif: '00000000T' });
    expect(enElCampo('nif')).not.toContain('No es válido');
  });

  it('si el alta ya se había registrado, lo dice y deja ir a verla', async () => {
    await abrir();
    await rellenar();

    await rechazar(await enviar(), 'CLAVE_REUTILIZADA');

    expect(texto()).toContain('ya se había registrado');
    const enlace = pantalla().querySelector<HTMLAnchorElement>('.resumen a')!;
    expect(enlace.getAttribute('href')).toBe('/expedientes?nif=12345678Z');
    enlace.click();
    await vi.waitFor(() => expect(url()).toBe('/expedientes?nif=12345678Z'));
  });

  it('con algo escrito, salir pide confirmación', async () => {
    await abrir();
    await escribir({ nombre: 'Ana' });

    // Con la pregunta en pantalla la navegación sigue abierta: no se puede esperar a «estable»
    const cancelar = async () => {
      boton('Cancelar').click();
      await vi.waitFor(() => expect(texto()).toContain('Hay datos sin guardar.'));
    };

    await cancelar();
    await pulsar('Seguir editando');
    expect(url()).toBe('/expedientes/nuevo');
    expect(texto()).not.toContain('Hay datos sin guardar.');

    await cancelar();
    await pulsar('Descartar');
    await vi.waitFor(() => expect(url()).toBe('/expedientes'));
  });

  it('recargar la página con algo escrito también avisa', async () => {
    await abrir();
    const recargar = () => {
      const evento = new Event('beforeunload', { cancelable: true });
      window.dispatchEvent(evento);
      return evento.defaultPrevented;
    };

    expect(recargar()).toBe(false);
    await escribir({ nombre: 'Ana' });
    expect(recargar()).toBe(true);
  });

  it('sin nada escrito, sale sin preguntar', async () => {
    await abrir();

    await pulsar('Cancelar');

    await vi.waitFor(() => expect(url()).toBe('/expedientes'));
  });
});
