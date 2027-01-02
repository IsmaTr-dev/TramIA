import { leerEsquema, leerImporte, modeloInicial, valoresDe } from './esquema';
import esquemas from './esquemas.fixture.json';

describe('leerEsquema', () => {
  it('saca los campos en el orden de x-orden, con su control', () => {
    const campos = leerEsquema(esquemas.SOLICITUD);

    expect(campos.map((c) => `${c.nombre}:${c.control}`)).toEqual([
      'titulo:texto',
      'descripcion:area',
      'presupuestoTotal:importe',
      'importeSolicitado:importe',
      'fechaInicioPrevista:fecha',
    ]);
    expect(campos.every((c) => c.obligatorio)).toBe(true);
    expect(campos[0]).toMatchObject({ etiqueta: 'Título del proyecto', maximoLargo: 200 });
  });

  it('pone a cada valor de una lista su etiqueta', () => {
    const campos = leerEsquema(esquemas.VALORACION);

    expect(campos.map((c) => c.control)).toEqual(['entero', 'area', 'lista']);
    expect(campos[0]).toMatchObject({ minimo: 0, maximo: 100 });
    expect(campos[2].opciones).toEqual([
      { valor: 'FAVORABLE', etiqueta: 'Favorable' },
      { valor: 'DESFAVORABLE', etiqueta: 'Desfavorable' },
    ]);
  });

  it('entiende las condiciones de la resolución', () => {
    const importe = leerEsquema(esquemas.RESOLUCION)[1];

    expect(importe.nombre).toBe('importeConcedido');
    expect(importe.obligatorio).toBe(false);
    expect(importe.obligatorioSi).toEqual([{ campo: 'sentido', valor: 'CONCEDIDA' }]);
    expect(importe.ocultoSi).toEqual([{ campo: 'sentido', valor: 'DENEGADA' }]);
  });

  const con = (campo: object, raiz: object = {}) => ({
    type: 'object',
    properties: { x: campo },
    ...raiz,
  });

  it.each([
    ['un tipo que no cubre', con({ type: 'boolean' })],
    ['una palabra que no cubre', con({ type: 'string', pattern: '^a' })],
    ['un formato que no cubre', con({ type: 'string', format: 'email' })],
    ['una construcción que no cubre', con({ type: 'string' }, { oneOf: [] })],
    ['una condición distinta', con({ type: 'string' }, { allOf: [{ if: {}, then: {} }] })],
    ['un campo fuera de x-orden', con({ type: 'string' }, { 'x-orden': [] })],
  ])('falla ante %s, sin callarse el campo', (_, esquema) => {
    expect(() => leerEsquema(esquema)).toThrow();
  });
});

describe('leerImporte', () => {
  it.each([
    ['1.234,56', 1234.56],
    ['1234', 1234],
    ['1234,5', 1234.5],
    [' 1.000.000 ', 1000000],
    ['0,50', 0.5],
    ['9999999999999,99', 9999999999999.99],
  ])('lee %s', (texto, numero) => {
    expect(leerImporte(texto)).toBe(numero);
  });

  it.each(['', 'abc', '1234.5', '12.34', '0.500', '1,234', '-1', '1e3', '10000000000000'])(
    'no adivina «%s»',
    (texto) => {
      expect(leerImporte(texto)).toBeNull();
    },
  );
});

describe('modelo y valores', () => {
  const campos = leerEsquema(esquemas.RESOLUCION);

  it('el modelo son textos, con la coma en los importes', () => {
    expect(modeloInicial(campos, { sentido: 'CONCEDIDA', importeConcedido: 1234.5 })).toEqual({
      sentido: 'CONCEDIDA',
      importeConcedido: '1234,5',
      fecha: '',
      motivacion: '',
    });
  });

  it('se envía lo relleno, con su tipo y sin lo oculto', () => {
    const modelo = {
      sentido: 'CONCEDIDA',
      importeConcedido: '1.234,5',
      fecha: '  ',
      motivacion: 'Bien',
    };

    expect(valoresDe(campos, modelo)).toEqual({
      sentido: 'CONCEDIDA',
      importeConcedido: 1234.5,
      motivacion: 'Bien',
    });
    expect(valoresDe(campos, { ...modelo, sentido: 'DENEGADA' })).toEqual({
      sentido: 'DENEGADA',
      motivacion: 'Bien',
    });
  });
});
