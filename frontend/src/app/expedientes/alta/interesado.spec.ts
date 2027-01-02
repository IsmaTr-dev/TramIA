import { aDatosInteresado, esNif, SIN_INTERESADO } from './interesado';

describe('esNif', () => {
  it.each(['12345678Z', '12.345.678-z', ' x1234567l '])('admite «%s»', (nif) => {
    expect(esNif(nif)).toBe(true);
  });

  it.each(['12345678A', '1234567L', 'A12345678', ''])('rechaza «%s»', (nif) => {
    expect(esNif(nif)).toBe(false);
  });
});

describe('aDatosInteresado', () => {
  it('manda los datos normalizados y sin los opcionales vacíos', () => {
    const datos = aDatosInteresado({
      ...SIN_INTERESADO,
      nif: '12.345.678-z',
      nombre: ' Ana ',
      sexo: 'MUJER',
      codigoPostal: '41001 ',
      email: ' ana@example.com',
      telefono: '600 123 456',
      piso: '  ',
    });

    expect(datos).toMatchObject({
      nif: '12345678Z',
      nombre: 'Ana',
      codigoPostal: '41001',
      email: 'ana@example.com',
      telefono: '600123456',
    });
    expect(datos).not.toHaveProperty('piso');
    expect(datos).not.toHaveProperty('letra');
  });
});
