import { required, SchemaPathTree, validate } from '@angular/forms/signals';
import { DatosInteresado, ProvinciaCatalogo } from '../../api';

export interface Interesado {
  nif: string;
  nombre: string;
  apellidos: string;
  sexo: string;
  email: string;
  telefono: string;
  provinciaId: string;
  municipio: string;
  codigoPostal: string;
  calle: string;
  numero: string;
  piso: string;
  letra: string;
}

export interface CampoInteresado {
  nombre: keyof Interesado;
  etiqueta: string;
  /** Columnas que ocupa, de seis. */
  ancho: 1 | 2 | 3;
  /** Lo que se pide cuando falta. Sin él, el campo es opcional. */
  falta?: string;
  inputmode?: 'email' | 'tel' | 'numeric';
}

/** En el orden en que se ven: la dirección empieza por la provincia. */
export const CAMPOS_INTERESADO: CampoInteresado[] = [
  { nombre: 'nif', etiqueta: 'NIF o NIE', ancho: 2, falta: 'Indica el NIF o NIE' },
  { nombre: 'nombre', etiqueta: 'Nombre', ancho: 2, falta: 'Indica el nombre' },
  { nombre: 'apellidos', etiqueta: 'Apellidos', ancho: 2, falta: 'Indica los apellidos' },
  { nombre: 'sexo', etiqueta: 'Sexo', ancho: 2, falta: 'Indica el sexo' },
  {
    nombre: 'email',
    etiqueta: 'Correo electrónico',
    ancho: 2,
    falta: 'Indica el correo electrónico',
    inputmode: 'email',
  },
  { nombre: 'telefono', etiqueta: 'Teléfono', ancho: 2, inputmode: 'tel' },
  { nombre: 'provinciaId', etiqueta: 'Provincia', ancho: 2, falta: 'Indica la provincia' },
  { nombre: 'municipio', etiqueta: 'Municipio', ancho: 2, falta: 'Indica el municipio' },
  {
    nombre: 'codigoPostal',
    etiqueta: 'Código postal',
    ancho: 2,
    falta: 'Indica el código postal',
    inputmode: 'numeric',
  },
  { nombre: 'calle', etiqueta: 'Calle', ancho: 3, falta: 'Indica la calle' },
  { nombre: 'numero', etiqueta: 'Número', ancho: 1, falta: 'Indica el número' },
  { nombre: 'piso', etiqueta: 'Piso', ancho: 1 },
  { nombre: 'letra', etiqueta: 'Letra', ancho: 1 },
];

export const SIN_INTERESADO = Object.fromEntries(
  CAMPOS_INTERESADO.map((campo) => [campo.nombre, '']),
) as unknown as Interesado;

const LETRAS = 'TRWAGMYFPDXBNJZSQVHLCKE';

const sinSeparadores = (texto: string): string => texto.replace(/[\s.-]/g, '');

export function esNif(texto: string): boolean {
  const partes = /^([XYZ]\d{7}|\d{8})([A-Z])$/.exec(sinSeparadores(texto).toUpperCase());
  if (!partes) return false;
  // En un NIE, la X, Y o Z inicial cuenta como 0, 1 o 2
  const numero = Number(partes[1].replace(/^[XYZ]/, (inicial) => String('XYZ'.indexOf(inicial))));
  return LETRAS[numero % 23] === partes[2];
}

/** Las mismas reglas que el servidor, ni más estrictas ni más laxas. */
export function reglasDelInteresado(
  ruta: SchemaPathTree<Interesado>,
  provincias: ProvinciaCatalogo[],
): void {
  for (const { nombre, falta } of CAMPOS_INTERESADO) {
    if (!falta) continue;
    required(ruta[nombre], { message: falta });
    validate(ruta[nombre], ({ value }) =>
      value() && !value().trim() ? { kind: 'required', message: falta } : undefined,
    );
  }
  const si = (vale: boolean, message: string) => (vale ? undefined : { kind: 'formato', message });

  validate(ruta.nif, ({ value }) =>
    si(!value().trim() || esNif(value()), 'Revisa el NIF: el formato o la letra no son válidos'),
  );
  validate(ruta.email, ({ value }) => {
    const email = value().trim();
    return si(
      !email || /^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(email),
      'Escribe un correo como nombre@dominio.es',
    );
  });
  validate(ruta.telefono, ({ value }) => {
    const telefono = sinSeparadores(value());
    return si(!telefono || /^\d{9}$/.test(telefono), 'El teléfono tiene 9 cifras');
  });
  validate(ruta.codigoPostal, ({ value, valueOf }) => {
    const codigo = value().trim();
    if (!codigo) return undefined;
    if (!/^\d{5}$/.test(codigo)) return si(false, 'El código postal tiene 5 cifras');
    const provincia = provincias.find((p) => p.id === valueOf(ruta.provinciaId));
    return si(
      !provincia || codigo.startsWith(provincia.codigo),
      'No corresponde a la provincia elegida',
    );
  });
}

export function aDatosInteresado(interesado: Interesado): DatosInteresado {
  const limpio = Object.fromEntries(
    Object.entries(interesado)
      .map(([campo, valor]) => [campo, valor.trim()])
      .filter(([, valor]) => valor),
  ) as unknown as DatosInteresado;
  if (limpio.nif) {
    limpio.nif = sinSeparadores(limpio.nif).toUpperCase();
  }
  if (limpio.telefono) {
    limpio.telefono = sinSeparadores(limpio.telefono);
  }
  return limpio;
}
