import { aIso, leerFecha } from './fecha';

describe('leerFecha', () => {
  it.each([
    ['15/03/2027', '2027-03-15'],
    ['1/3/2027', '2027-03-01'],
    [' 29-02-2028 ', '2028-02-29'],
  ])('lee %s como día, mes y año', (texto, iso) => {
    expect(aIso(leerFecha(texto)!)).toBe(iso);
  });

  it.each(['', '31/02/2027', '29/02/2027', '13/13/2027', '15/03/27', '2027-03-15', 'mañana'])(
    'no adivina «%s»',
    (texto) => {
      expect(leerFecha(texto)).toBeNull();
    },
  );
});
