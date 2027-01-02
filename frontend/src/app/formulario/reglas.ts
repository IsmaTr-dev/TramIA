import { hidden, required, SchemaPath, SchemaPathTree, validate } from '@angular/forms/signals';
import { Campo, leerImporte, Modelo, oculto } from './esquema';
import { deIso } from './fecha';

const FALTA = 'Falta este dato';

/** Los caracteres que cuenta JSON Schema, no las unidades de UTF-16. */
export const largo = (texto: string): number => [...texto].length;

/**
 * Separa lo que falta de lo que está mal: un borrador admite lo primero.
 *
 * @param ruta la parte del modelo donde están estos campos
 */
export function reglasDelFormulario(
  ruta: SchemaPathTree<Modelo>,
  campos: Campo[],
  { exigirObligatorios }: { exigirObligatorios: boolean },
): void {
  const de = (nombre: string) => (ruta as unknown as Record<string, SchemaPath<string>>)[nombre];

  for (const campo of campos) {
    const destino = de(campo.nombre);

    if (campo.ocultoSi.length) {
      hidden(destino, {
        when: ({ valueOf }) => oculto(campo, (nombre) => valueOf(de(nombre))),
      });
    }

    const seExige = (valorDe: (nombre: string) => string) =>
      exigirObligatorios &&
      (campo.obligatorio || campo.obligatorioSi.some((c) => valorDe(c.campo) === c.valor));

    required(destino, {
      message: FALTA,
      when: ({ valueOf }) => seExige((nombre) => valueOf(de(nombre))),
    });

    validate(destino, ({ value, valueOf }) => {
      const texto = value();
      if (!texto.trim()) {
        // Solo espacios es no haber escrito nada; required da por bueno el texto
        return texto && seExige((nombre) => valueOf(de(nombre)))
          ? { kind: 'required', message: FALTA }
          : undefined;
      }
      const motivo = motivoDeRechazo(campo, texto);
      return motivo ? { kind: 'formato', message: motivo } : undefined;
    });
  }
}

function motivoDeRechazo(campo: Campo, texto: string): string | null {
  switch (campo.control) {
    case 'importe':
      // El esquema exige que sea mayor que cero
      if (leerImporte(texto)) return null;
      // «1234.5» o «10.50»: el punto está haciendo de coma
      return /\.\d{1,2}$/.test(texto.trim())
        ? 'Usa la coma para los decimales, como 1.234,56'
        : 'Escribe un importe mayor que cero, como 1.234,56';
    case 'entero': {
      const numero = /^-?\d+$/.test(texto.trim()) ? Number(texto) : NaN;
      const vale = numero >= (campo.minimo ?? -Infinity) && numero <= (campo.maximo ?? Infinity);
      return vale ? null : `Escribe un número entero entre ${campo.minimo} y ${campo.maximo}`;
    }
    case 'fecha':
      return deIso(texto) ? null : 'La fecha no es válida: escríbela como dd/mm/aaaa';
    default:
      return campo.maximoLargo !== undefined && largo(texto) > campo.maximoLargo
        ? `Acorta el texto hasta ${campo.maximoLargo} caracteres`
        : null;
  }
}
