import { CanDeactivateFn } from '@angular/router';
// Solo el tipo: la pantalla de alta se sigue cargando bajo demanda
import type { Alta } from './alta';

export const confirmarSalida: CanDeactivateFn<Alta> = (alta) => alta.puedeSalir();
