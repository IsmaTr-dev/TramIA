import { Routes } from '@angular/router';
import { confirmarSalida } from './expedientes/alta/salida';

export const routes: Routes = [
  {
    path: 'expedientes',
    title: 'Expedientes · TramIA',
    loadComponent: () => import('./expedientes/buscador/buscador').then((m) => m.Buscador),
  },
  // Antes que ':id', para que «nuevo» no se tome por un identificador
  {
    path: 'expedientes/nuevo',
    title: 'Nuevo expediente · TramIA',
    loadComponent: () => import('./expedientes/alta/alta').then((m) => m.Alta),
    canDeactivate: [confirmarSalida],
  },
  {
    path: 'expedientes/:id',
    title: 'Escritorio de tramitación · TramIA',
    loadComponent: () => import('./expedientes/escritorio/escritorio').then((m) => m.Escritorio),
  },
  { path: '**', redirectTo: 'expedientes' },
];
