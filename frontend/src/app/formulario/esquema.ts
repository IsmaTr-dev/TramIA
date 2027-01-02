/** Del JSON Schema de una fase, lo que hace falta para pintarla. Solo cubre los datos semilla. */
export type Control = 'texto' | 'area' | 'fecha' | 'lista' | 'importe' | 'entero';

export interface Condicion {
  campo: string;
  valor: string;
}

export interface Campo {
  nombre: string;
  etiqueta: string;
  control: Control;
  obligatorio: boolean;
  obligatorioSi: Condicion[];
  /** El esquema no admite el campo en estos casos. */
  ocultoSi: Condicion[];
  opciones: { valor: string; etiqueta: string }[];
  maximoLargo?: number;
  minimo?: number;
  maximo?: number;
}

/** Lo que hay escrito en los controles. */
export type Modelo = Record<string, string>;

type Objeto = Record<string, unknown>;

const DE_LA_RAIZ = [
  '$schema',
  'type',
  'additionalProperties',
  'properties',
  'required',
  'allOf',
  'x-orden',
];
const DE_UN_CAMPO = [
  'type',
  'title',
  'maxLength',
  'format',
  'enum',
  'minimum',
  'maximum',
  'exclusiveMinimum',
  'x-control',
  'x-etiquetas',
];

export function leerEsquema(esquema: object): Campo[] {
  const raiz = esquema as Objeto;
  admitir(raiz, DE_LA_RAIZ, 'el formulario');
  const propiedades = (raiz['properties'] ?? {}) as Record<string, Objeto>;
  const orden = (raiz['x-orden'] ?? Object.keys(propiedades)) as string[];
  if ([...orden].sort().join() !== Object.keys(propiedades).sort().join()) {
    throw new Error('x-orden no recoge los campos del formulario');
  }
  const obligatorios = (raiz['required'] ?? []) as string[];
  const campos = orden.map((nombre) =>
    campo(nombre, propiedades[nombre], obligatorios.includes(nombre)),
  );
  for (const condicional of (raiz['allOf'] ?? []) as Objeto[]) {
    aplicar(condicional, campos);
  }
  return campos;
}

function campo(nombre: string, propiedad: Objeto, obligatorio: boolean): Campo {
  admitir(propiedad, DE_UN_CAMPO, nombre);
  const etiquetas = (propiedad['x-etiquetas'] ?? {}) as Record<string, string>;
  return {
    nombre,
    etiqueta: (propiedad['title'] as string) ?? nombre,
    control: control(nombre, propiedad),
    obligatorio,
    obligatorioSi: [],
    ocultoSi: [],
    opciones: ((propiedad['enum'] ?? []) as string[]).map((valor) => ({
      valor,
      etiqueta: etiquetas[valor] ?? valor,
    })),
    maximoLargo: propiedad['maxLength'] as number | undefined,
    minimo: propiedad['minimum'] as number | undefined,
    maximo: propiedad['maximum'] as number | undefined,
  };
}

function control(nombre: string, propiedad: Objeto): Control {
  const { type, format } = propiedad;
  const pedido = propiedad['x-control'];
  if (type === 'string' && format === 'date') return 'fecha';
  if (type === 'string' && format === undefined) {
    if (propiedad['enum']) return 'lista';
    if (pedido === undefined) return 'texto';
    if (pedido === 'textarea') return 'area';
  }
  if (type === 'number' && pedido === 'importe' && propiedad['exclusiveMinimum'] === 0) {
    return 'importe';
  }
  if (type === 'integer' && pedido === undefined) return 'entero';
  throw new Error(`No se sabe pintar el campo ${nombre}`);
}

/** Solo una forma: si un campo vale algo, otro es obligatorio o no se admite. */
function aplicar(condicional: Objeto, campos: Campo[]): void {
  const si = condicional['if'] as { properties?: Record<string, { const?: string }> };
  const entonces = condicional['then'] as {
    required?: string[];
    properties?: Record<string, unknown>;
  };
  const [primera, ...resto] = Object.entries(si?.properties ?? {});
  if (!primera || resto.length || typeof primera[1].const !== 'string' || !entonces) {
    throw new Error('No se sabe aplicar una condición del formulario');
  }
  admitir(condicional, ['if', 'then'], 'una condición');
  admitir(entonces, ['required', 'properties'], 'una condición');
  const condicion = { campo: primera[0], valor: primera[1].const };
  const buscar = (nombre: string): Campo => {
    const encontrado = campos.find((c) => c.nombre === nombre);
    if (!encontrado) throw new Error(`La condición nombra un campo que no existe: ${nombre}`);
    return encontrado;
  };
  for (const nombre of entonces.required ?? []) {
    buscar(nombre).obligatorioSi.push(condicion);
  }
  for (const [nombre, admitido] of Object.entries(entonces.properties ?? {})) {
    if (admitido !== false) throw new Error('No se sabe aplicar una condición del formulario');
    buscar(nombre).ocultoSi.push(condicion);
  }
}

function admitir(objeto: object, claves: string[], donde: string): void {
  const otra = Object.keys(objeto).find((clave) => !claves.includes(clave));
  if (otra) {
    throw new Error(`No se admite «${otra}» en ${donde}`);
  }
}

/**
 * Coma decimal y, si se quiere, puntos de millares. Hasta 13 cifras enteras y 2 decimales, para
 * que el número viaje exacto. Devuelve null ante cualquier otra cosa, sin adivinar.
 */
export function leerImporte(texto: string): number | null {
  const partes = /^([1-9]\d{0,2}(?:\.\d{3})+|\d+)(?:,(\d{1,2}))?$/.exec(texto.trim());
  if (!partes) return null;
  const enteros = partes[1].replaceAll('.', '');
  if (enteros.length > 13) return null;
  return Number(`${enteros}.${partes[2] ?? '0'}`);
}

export function modeloInicial(campos: Campo[], valores: Objeto = {}): Modelo {
  return Object.fromEntries(
    campos.map(({ nombre, control }) => {
      const texto = String(valores[nombre] ?? '');
      return [nombre, control === 'importe' ? texto.replace('.', ',') : texto];
    }),
  );
}

export function oculto(campo: Campo, valorDe: (nombre: string) => string): boolean {
  return campo.ocultoSi.some((c) => valorDe(c.campo) === c.valor);
}

/** Lo que se envía: solo lo relleno y visible, y los números como números. */
export function valoresDe(campos: Campo[], modelo: Modelo): Objeto {
  const valores: Objeto = {};
  for (const campo of campos) {
    const texto = modelo[campo.nombre] ?? '';
    if (!texto.trim() || oculto(campo, (nombre) => modelo[nombre])) continue;
    if (campo.control === 'importe') {
      valores[campo.nombre] = leerImporte(texto);
    } else if (campo.control === 'entero') {
      valores[campo.nombre] = Number(texto);
    } else {
      valores[campo.nombre] = texto;
    }
  }
  return valores;
}
