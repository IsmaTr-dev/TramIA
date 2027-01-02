import { HttpErrorResponse } from '@angular/common/http';
import { leerError } from './errores';

const respuesta = (status: number, error: unknown) => new HttpErrorResponse({ status, error });

describe('leerError', () => {
  it('lee el ProblemDetail del servicio', () => {
    const problema = {
      codigo: 'DATOS_NO_VALIDOS',
      detail: 'Los datos del interesado no son válidos',
      campos: [{ campo: 'interesado.nif', motivo: 'no es válido' }],
      documentos: [],
    };

    expect(leerError(respuesta(422, problema))).toEqual({
      codigo: 'DATOS_NO_VALIDOS',
      mensaje: 'Los datos del interesado no son válidos',
      campos: problema.campos,
      documentos: [],
    });
  });

  it('explica el 413 que da el proxy, que no es un ProblemDetail', () => {
    const error = leerError(respuesta(413, '<html>413 Request Entity Too Large</html>'));

    expect(error.codigo).toBeNull();
    expect(error.mensaje).toBe('Los ficheros superan el tamaño admitido.');
  });

  it.each([0, 500, 502, 503, 504])('sin respuesta del servicio (%i) lo dice', (estado) => {
    expect(leerError(respuesta(estado, '<html></html>')).mensaje).toBe(
      'No se puede contactar con el servicio.',
    );
  });

  it('no se inventa nada ante cualquier otro fallo', () => {
    expect(leerError(new Error('x'))).toEqual({
      codigo: null,
      mensaje: 'La petición ha fallado.',
      campos: [],
      documentos: [],
    });
  });
});
