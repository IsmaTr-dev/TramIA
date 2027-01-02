import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: 'expedientes',
    title: 'Expedientes · TramIA',
    loadComponent: () => import('./expedientes/buscador/buscador').then((m) => m.Buscador),
  },
  {
    path: 'expedientes/:id',
    title: 'Escritorio de tramitación · TramIA',
    loadComponent: () => import('./expedientes/escritorio/escritorio').then((m) => m.Escritorio),
  },
  { path: '**', redirectTo: 'expedientes' },
];
