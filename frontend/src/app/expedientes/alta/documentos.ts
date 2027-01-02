import { DefinicionProcedimiento } from '../../api';

const MAXIMO_BYTES = 10 * 1024 * 1024;

export interface Hueco {
  tipo: string;
  nombre: string;
  obligatorio: boolean;
}

/** Un hueco por cada tipo que admite la fase inicial, los obligatorios delante. */
export function huecosDe(procedimiento: DefinicionProcedimiento, fase: string): Hueco[] {
  const { transiciones, tiposDocumento } = procedimiento;
  const exigidos = transiciones
    .filter((t) => t.origen === fase)
    .flatMap((t) => t.documentosRequeridos);
  const permitidos = procedimiento.fases.find((f) => f.codigo === fase)?.documentosPermitidos ?? [];
  return permitidos
    .map((tipo) => ({
      tipo,
      nombre: tiposDocumento.find((t) => t.codigo === tipo)?.nombre ?? tipo,
      obligatorio: exigidos.includes(tipo),
    }))
    .sort((a, b) => Number(b.obligatorio) - Number(a.obligatorio));
}

/** Se comprueba aquí porque el error del servidor no dice qué fichero falla. */
export async function motivoDeRechazo(fichero: File): Promise<string | null> {
  if ((await fichero.slice(0, 5).text()) !== '%PDF-') {
    return 'Este fichero no es un PDF';
  }
  return fichero.size > MAXIMO_BYTES ? 'Este fichero supera los 10 MB' : null;
}
