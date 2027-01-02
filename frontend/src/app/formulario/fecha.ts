import { Injectable } from '@angular/core';
import { MatDateFormats, NativeDateAdapter } from '@angular/material/core';
import { MatDatepickerIntl } from '@angular/material/datepicker';

/** «1/3/2027» es el 1 de marzo. Devuelve null si no es un día que exista. */
export function leerFecha(texto: string): Date | null {
  const partes = /^(\d{1,2})[/.-](\d{1,2})[/.-]([1-9]\d{3})$/.exec(texto.trim());
  if (!partes) return null;
  const [dia, mes, anio] = [Number(partes[1]), Number(partes[2]), Number(partes[3])];
  const fecha = new Date(anio, mes - 1, dia);
  // Un 31 de febrero se correría a marzo
  return fecha.getMonth() === mes - 1 && fecha.getDate() === dia ? fecha : null;
}

const dos = (numero: number): string => String(numero).padStart(2, '0');

/** «2027-03-01», como la espera la API. */
export function aIso(fecha: Date): string {
  return `${fecha.getFullYear()}-${dos(fecha.getMonth() + 1)}-${dos(fecha.getDate())}`;
}

export function deIso(texto: string): Date | null {
  const partes = /^([1-9]\d{3})-(\d{2})-(\d{2})$/.exec(texto);
  return partes && leerFecha(`${partes[3]}/${partes[2]}/${partes[1]}`);
}

/** El de Material leería «01/03» al estilo inglés y empezaría la semana en domingo. */
@Injectable()
export class AdaptadorFecha extends NativeDateAdapter {
  override parse(valor: unknown): Date | null {
    const texto = String(valor ?? '').trim();
    // Con null, Material borraría lo escrito al salir del campo
    return texto ? (leerFecha(texto) ?? this.invalid()) : null;
  }

  override getFirstDayOfWeek(): number {
    return 1;
  }
}

export const FORMATOS_DE_FECHA: MatDateFormats = {
  parse: { dateInput: null },
  display: {
    dateInput: { day: '2-digit', month: '2-digit', year: 'numeric' },
    monthYearLabel: { month: 'short', year: 'numeric' },
    dateA11yLabel: { day: 'numeric', month: 'long', year: 'numeric' },
    monthYearA11yLabel: { month: 'long', year: 'numeric' },
  },
};

@Injectable()
export class TextosDelCalendario extends MatDatepickerIntl {
  override calendarLabel = 'Calendario';
  override openCalendarLabel = 'Abrir el calendario';
  override closeCalendarLabel = 'Cerrar el calendario';
  override prevMonthLabel = 'Mes anterior';
  override nextMonthLabel = 'Mes siguiente';
  override prevYearLabel = 'Año anterior';
  override nextYearLabel = 'Año siguiente';
  override prevMultiYearLabel = '24 años anteriores';
  override nextMultiYearLabel = '24 años siguientes';
  override switchToMonthViewLabel = 'Elegir el día';
  override switchToMultiYearViewLabel = 'Elegir el mes y el año';
}
